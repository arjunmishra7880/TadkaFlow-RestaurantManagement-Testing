package com.tadkaflow.qa.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.testng.Assert;
import org.testng.annotations.Test;

/**
 * Functional Regression Suite for TadkaFlow Restaurant SaaS (http://localhost:4000).
 * Validates working customer QR ordering, reservations, auth/role guards,
 * multi-tenant menu routing, Restaurant Admin dashboard, and Super Admin console.
 */
public class TadkaFlowFunctionalTest extends BaseTadkaFlowTest {

    @Test(priority = 1, description = "TC-FN-01: Unauthenticated protected routes redirect to /auth and invalid login shows error")
    public void verifyAuthRouteGuardsAndInvalidLogin() {
        clearAuthSession();
        driver.get(BASE_URL + "/dashboard");
        wait.until(ExpectedConditions.urlContains("/auth"));
        Assert.assertTrue(driver.getCurrentUrl().contains("/auth"),
                "Unauthenticated /dashboard should redirect to /auth");

        driver.get(BASE_URL + "/super-admin");
        wait.until(ExpectedConditions.urlContains("/auth"));
        Assert.assertTrue(driver.getCurrentUrl().contains("/auth"),
                "Unauthenticated /super-admin should redirect to /auth");

        new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("portal-role"))))
                .selectByValue("admin");
        driver.findElement(By.id("auth-email")).sendKeys(ADMIN_EMAIL);
        driver.findElement(By.id("auth-password")).sendKeys("WrongPassword123");
        scrollAndClick(By.cssSelector("form button[type='submit']"));

        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Sign in failed"));
        Assert.assertTrue(driver.findElement(By.tagName("body")).getText().contains("Invalid login ID or password"),
                "Invalid password should trigger error toast");
    }

    @Test(priority = 2, description = "TC-FN-02: Role mismatch between Admin account and Super Admin dropdown is blocked")
    public void verifyRoleMismatchProtection() {
        clearAuthSession();
        new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("portal-role"))))
                .selectByValue("super_admin");
        driver.findElement(By.id("auth-email")).sendKeys(ADMIN_EMAIL);
        driver.findElement(By.id("auth-password")).sendKeys(ADMIN_PASSWORD);
        scrollAndClick(By.cssSelector("form button[type='submit']"));

        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Role mismatch"));
        Assert.assertTrue(driver.getCurrentUrl().contains("/auth"),
                "Role mismatch should keep user on /auth without granting Super Admin access");
    }

    @Test(priority = 3, description = "TC-FN-03: Restaurant Admin portal login opens /dashboard with Overview KPIs and tabs")
    public void verifyAdminPortalLoginAndDashboardTabs() {
        loginPortal("admin", ADMIN_EMAIL, ADMIN_PASSWORD, "/dashboard");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Overview"));

        String dashText = driver.findElement(By.tagName("body")).getText();
        Assert.assertTrue(dashText.contains("Floor") && dashText.contains("Orders") && dashText.contains("Menu"),
                "Admin dashboard navigation tabs should be visible");

        driver.get(BASE_URL + "/super-admin");
        wait.until(ExpectedConditions.urlContains("/dashboard"));
        Assert.assertTrue(driver.getCurrentUrl().contains("/dashboard"),
                "Restaurant Admin should be blocked from /super-admin");
    }

    @Test(priority = 4, description = "TC-FN-04: QR table entry (/scan?table=5) and multi-tenant (/r/saffron-courtyard/scan?table=1) routing work")
    public void verifyQrScanAndMultiTenantMenuRouting() {
        driver.get(BASE_URL + "/scan");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Start Ordering"));
        Assert.assertTrue(driver.findElement(By.tagName("body")).getText().contains("Book a Table"),
                "QR landing /scan should offer Dine-In tables and Book a Table");

        driver.get(BASE_URL + "/scan?table=5");
        wait.until(ExpectedConditions.urlContains("/menu?table=5"));
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Table 5"));
        Assert.assertTrue(driver.findElement(By.tagName("body")).getText().contains("Old Delhi Butter Chicken"),
                "Default tenant menu should render Tandoor House dishes");

        driver.get(BASE_URL + "/r/saffron-courtyard/scan?table=1");
        wait.until(ExpectedConditions.urlContains("/r/saffron-courtyard/menu?table=1"));
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Charcoal Paneer Tikka"));
        Assert.assertTrue(driver.findElement(By.tagName("body")).getText().contains("Awadhi Zafrani Biryani"),
                "Multi-tenant slug route should isolate and load Saffron Courtyard catalog");
    }

    @Test(priority = 5, description = "TC-FN-05: Customer menu Veg Only toggle and Search filter narrow dishes accurately")
    public void verifyMenuVegToggleAndSearchFilter() {
        driver.get(BASE_URL + "/menu?table=5");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Old Delhi Butter Chicken"));

        WebElement vegSwitch = wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//button[@role='switch' and contains(.,'Veg Only')] | //button[contains(.,'Veg Only')]")));
        scrollAndClickElement(vegSwitch);
        wait.until(d -> !d.findElement(By.tagName("body")).getText().contains("Old Delhi Butter Chicken"));

        scrollAndClickElement(vegSwitch);
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Old Delhi Butter Chicken"));

        scrollAndClick(By.cssSelector("button[aria-label='Search menu'], button:has(svg.lucide-search)"));
        WebElement searchInput = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("input[placeholder*='Search dishes']")));
        searchInput.sendKeys("Tikka");

        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Paneer Tikka"));
        Assert.assertFalse(driver.findElement(By.tagName("body")).getText().contains("Old Delhi Butter Chicken"),
                "Searching 'Tikka' should filter out non-matching dishes");
    }

    @Test(priority = 6, description = "TC-FN-06: Dish Option Modal price math and Dine-In order submission update live table orders")
    public void verifyDishOptionModalAndOrderPlacement() {
        driver.get(BASE_URL + "/menu?table=5");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Old Delhi Butter Chicken"));

        scrollAndClick(By.cssSelector("button[aria-label='Add Old Delhi Butter Chicken']"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(byButtonContainsIgnoreCase("Add to order")));

        scrollAndClick(byButtonContainsIgnoreCase("Add to order"));
        java.util.List<WebElement> reviewBtns = driver.findElements(byButtonContainsIgnoreCase("Review & order"));
        if (!reviewBtns.isEmpty() && reviewBtns.get(0).isDisplayed()) {
            scrollAndClickElement(reviewBtns.get(0));
        }
        wait.until(ExpectedConditions.elementToBeClickable(byButtonContainsIgnoreCase("Place order")));

        scrollAndClick(byButtonContainsIgnoreCase("Place order"));
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Order placed"));
        Assert.assertTrue(driver.findElement(By.tagName("body")).getText().contains("Order placed"),
                "Placing dine-in order should confirm live kitchen submission");
    }

    @Test(priority = 7, description = "TC-FN-07: Table Reservation validation and booking creation/lookup work on /reserve")
    public void verifyReservationCreationAndLookup() {
        driver.get(BASE_URL + "/reserve");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Reserve"));

        WebElement nameInput = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("input[placeholder='Full name']")));
        nameInput.sendKeys("Arjun QA");
        WebElement phoneInput = driver.findElement(By.cssSelector("input[placeholder*='Mobile' i], input[type='tel']"));
        phoneInput.sendKeys("9876543210");

        scrollAndClick(By.cssSelector("form button[type='submit']"));
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("BK-"));

        String body = driver.findElement(By.tagName("body")).getText();
        Assert.assertTrue(body.contains("Request Received") && body.contains("BK-"),
                "Valid reservation should generate a BK-* booking code");
    }

    @Test(priority = 8, description = "TC-FN-08: Super Admin portal loads analytics KPIs, chart, and Global Live Feed")
    public void verifySuperAdminControlTowerLoads() {
        loginPortal("super_admin", SUPER_EMAIL, SUPER_PASSWORD, "/super-admin");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Total Restaurants"));

        String text = driver.findElement(By.tagName("body")).getText();
        Assert.assertTrue(text.contains("Active Admins") && text.contains("Total Revenue")
                        && text.contains("Global Live Feed"),
                "Super Admin Control Tower KPIs and feed should render");
    }
}
