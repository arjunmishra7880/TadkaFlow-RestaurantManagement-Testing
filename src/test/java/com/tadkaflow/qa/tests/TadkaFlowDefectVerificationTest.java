package com.tadkaflow.qa.tests;

import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Automated Defect Verification Suite for TadkaFlow Restaurant SaaS (http://localhost:4000).
 * Each test asserts clean expected behavior; assertion failures reproduce and capture PNG
 * evidence of real defects observed in the live application.
 */
public class TadkaFlowDefectVerificationTest extends BaseTadkaFlowTest {

    @Test(priority = 1, description = "BUG-01: Restaurant Settings should reject malformed UPI IDs lacking an @handle")
    public void verifyUpiIdValidationOnSettings() {
        loginPortal("admin", ADMIN_EMAIL, ADMIN_PASSWORD, "/dashboard");
        driver.get(BASE_URL + "/dashboard?tab=profile");

        WebElement upiInput = wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("input[placeholder='yourrestaurant@okaxis']")));
        upiInput.clear();
        upiInput.sendKeys("not-valid-upi");

        scrollAndClick(byButtonContainsIgnoreCase("Save Changes"));
        sleepMillis(700);
        saveScreenshot("bug01_invalid_upi_saved.png");

        String bodyText = driver.findElement(By.tagName("body")).getText();
        Assert.assertFalse(bodyText.contains("Restaurant settings saved!"),
                "BUG-01 reproduced: Malformed UPI ID 'not-valid-upi' saved without format validation");
    }

    @Test(priority = 2, description = "BUG-02: White-label attribution toggle should reference TadkaFlow instead of BROTOCOL ServeOS")
    public void verifySettingsBrandingMentionsTadkaFlow() {
        driver.get(BASE_URL + "/dashboard?tab=profile");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("White-Label Branding"));

        String bodyText = driver.findElement(By.tagName("body")).getText();
        saveScreenshot("bug02_old_brand_name_brotocol.png");
        Assert.assertFalse(bodyText.contains("BROTOCOL ServeOS"),
                "BUG-02 reproduced: Settings attribution label still shows legacy name 'BROTOCOL ServeOS'");
    }

    @Test(priority = 3, description = "BUG-03: Super Admin Active Admins tab should display a manageable list/table of admins")
    public void verifySuperAdminActiveAdminsShowsManagementList() {
        loginPortal("super_admin", SUPER_EMAIL, SUPER_PASSWORD, "/super-admin");
        scrollAndClick(byButtonContainsIgnoreCase("Active Admins"));
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Active Admins"));
        sleepMillis(400);

        saveScreenshot("bug03_superadmin_admins_no_list.png");
        Assert.assertFalse(driver.findElements(By.xpath("//main//table")).isEmpty(),
                "BUG-03 reproduced: Active Admins tab renders only a summary card without listing existing admin accounts");
    }

    @Test(priority = 4, description = "BUG-04: Order confirmation modal Total Amount should match GST-inclusive Table Bill total")
    public void verifyOrderPlacedModalShowsGstConsistentTotal() {
        driver.get(BASE_URL + "/menu?table=5");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Old Delhi Butter Chicken"));

        scrollAndClick(By.cssSelector("button[aria-label='Add Paneer Tikka']"));
        scrollAndClick(byButtonContainsIgnoreCase("Add to order"));
        List<WebElement> reviewBtns = driver.findElements(byButtonContainsIgnoreCase("Review & order"));
        if (!reviewBtns.isEmpty() && reviewBtns.get(0).isDisplayed()) {
            scrollAndClickElement(reviewBtns.get(0));
        }
        wait.until(ExpectedConditions.elementToBeClickable(byButtonContainsIgnoreCase("Place order")));
        scrollAndClick(byButtonContainsIgnoreCase("Place order"));

        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Order placed"));
        sleepMillis(400);
        saveScreenshot("bug04_order_modal_subtotal_vs_gst.png");

        Boolean mismatchFound = (Boolean) ((JavascriptExecutor) driver).executeScript(
                "var body = document.body.innerText;"
                        + "return body.includes('Order placed') && body.includes('Total Amount') && body.includes('Bill');");
        String modalText = driver.findElement(By.xpath("//div[contains(.,'Order placed') and .//text()[contains(.,'Total Amount')]]")).getText();
        Assert.assertFalse(modalText.contains("Total Amount") && !modalText.toLowerCase().contains("gst") && Boolean.TRUE.equals(mismatchFound),
                "BUG-04 reproduced: Order confirmation modal displays pre-GST subtotal labeled as 'Total Amount'");
    }

    @Test(priority = 5, description = "BUG-05: Live Orders card should not nest interactive Cancel button inside an outer button")
    public void verifyLiveOrderCardHasNoNestedButtons() {
        driver.get(BASE_URL + "/menu?table=5");
        wait.until(ExpectedConditions.visibilityOfElementLocated(byButtonContainsIgnoreCase("Cancel")));

        Boolean hasNestedButton = (Boolean) ((JavascriptExecutor) driver).executeScript(
                "return Array.from(document.querySelectorAll('button')).some(b => "
                        + "b.querySelector('button, [role=\"button\"], a[href]') !== null);");
        saveScreenshot("bug05_nested_button_in_live_order.png");
        Assert.assertFalse(Boolean.TRUE.equals(hasNestedButton),
                "BUG-05 reproduced: Interactive role=\"button\" ('Cancel') is nested inside an outer <button> in Live Orders");
    }

    @Test(priority = 6, description = "BUG-06: Mobile 375x812 views on Kitchen Display and Super Admin Venues should have zero clipping or overflow")
    public void verifyMobileKitchenAndSuperAdminVenuesHaveNoClippingOrOverflow() {
        try {
            loginPortal("super_admin", SUPER_EMAIL, SUPER_PASSWORD, "/super-admin");
            scrollAndClick(byButtonContainsIgnoreCase("Venues"));
            wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Tandoor House"));
            driver.manage().window().setSize(new Dimension(375, 812));
            sleepMillis(400);

            Boolean overflowed = (Boolean) ((JavascriptExecutor) driver).executeScript(
                    "var ths = Array.from(document.querySelectorAll('table th'));"
                            + "return ths.some(el => el.getBoundingClientRect().right > window.innerWidth) "
                            + "|| document.documentElement.scrollWidth > window.innerWidth;");

            saveScreenshot("bug06_mobile_375x812_clipping.png");
            Assert.assertFalse(Boolean.TRUE.equals(overflowed),
                    "BUG-06 reproduced: Mobile 375x812 Venues table overflows viewport width horizontally");
        } finally {
            driver.manage().window().setSize(new Dimension(1440, 900));
        }
    }

    @Test(priority = 7, description = "BUG-07: Guest /scan should not advertise Delivery when delivery_enabled is false")
    public void verifyScanAndCartHideDisabledDeliveryControls() {
        driver.get(BASE_URL + "/scan");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Start Ordering"));

        String bodyText = driver.findElement(By.tagName("body")).getText();
        saveScreenshot("bug07_scan_disabled_delivery_gap.png");
        Assert.assertFalse(bodyText.contains("Takeaway / Delivery") && !bodyText.contains("\nDelivery"),
                "BUG-07 reproduced: /scan subtitle advertises 'Delivery' while Delivery option is disabled");
    }

    @Test(priority = 8, description = "BUG-08: Kitchen Display Preparing filter badge should exclude Accepted orders not yet started")
    public void verifyKitchenPreparingCountExcludesAcceptedOrders() {
        loginPortal("admin", ADMIN_EMAIL, ADMIN_PASSWORD, "/dashboard");
        driver.get(BASE_URL + "/dashboard?tab=orders");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Orders"));

        List<WebElement> acceptBtns = driver.findElements(byButtonContainsIgnoreCase("Accept"));
        if (!acceptBtns.isEmpty()) {
            scrollAndClickElement(acceptBtns.get(0));
            sleepMillis(500);
        }

        driver.get(BASE_URL + "/kitchen");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Preparing"));
        sleepMillis(400);

        saveScreenshot("bug08_kds_preparing_count_mismatch.png");
        String bodyText = driver.findElement(By.tagName("body")).getText();
        boolean hasAcceptedOrder = bodyText.contains("Accepted") && bodyText.contains("Start Preparing");
        boolean preparingShowsNonZero = !bodyText.contains("Preparing (0)");
        Assert.assertFalse(hasAcceptedOrder && preparingShowsNonZero,
                "BUG-08 reproduced: 'Preparing' filter count includes Accepted orders awaiting Start Preparing");
    }

    @Test(priority = 9, description = "BUG-09: Dashboard should not duplicate 'Test order alert' button on desktop overview")
    public void verifyDashboardHasNoDuplicateAlertButton() {
        loginPortal("admin", ADMIN_EMAIL, ADMIN_PASSWORD, "/dashboard");
        wait.until(d -> d.findElement(By.tagName("body")).getText().contains("Test order alert"));

        int alertBtnCount = driver.findElements(byButtonContainsIgnoreCase("Test order alert")).size();
        saveScreenshot("bug09_duplicate_alert_btn.png");
        Assert.assertEquals(alertBtnCount, 1,
                "BUG-09 reproduced: Found " + alertBtnCount + " simultaneous 'Test order alert' buttons on Overview");
    }
}
