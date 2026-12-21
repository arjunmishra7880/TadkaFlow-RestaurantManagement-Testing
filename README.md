# TadkaFlow Restaurant SaaS — Selenium + TestNG QA & Defect Verification

Automated and manual QA testing project for the **TadkaFlow** white-label restaurant QR ordering & operations SaaS running locally at `http://localhost:4000` (cloned from `https://github.com/arjunmishra7880/TadkaFlow-Restaurant-SaaS`).

## Project Structure

```text
TadkaFlowTesting/
├── pom.xml                                          # Java 17, Selenium 4.55.0, TestNG 7.12.0
├── README.md
├── TadkaFlow_Bug_Report.pdf                         # Detailed Bug Report with captured screenshots
├── TadkaFlow_Test_Report.pdf                        # Automated + Manual Test Execution Report
├── TadkaFlow_Study_Guide.pdf                        # Architecture & Interview Preparation Guide
├── screenshots/                                     # Live defect PNG screenshots captured by Selenium
└── src/test/
    ├── java/com/tadkaflow/qa/tests/
    │   ├── BaseTadkaFlowTest.java                   # Shared Chrome setup, config, portal login, screenshots
    │   ├── TadkaFlowFunctionalTest.java             # 8 functional regression tests (expected PASS)
    │   └── TadkaFlowDefectVerificationTest.java     # 9 live defect verification tests (expected FAIL)
    └── resources/
        ├── config.properties                        # Localhost URL & seeded admin credentials
        └── testng.xml                               # TestNG suite executing both groups
```

## How to Open & Run in Eclipse

1. Start the **TadkaFlow** server locally on **`http://localhost:4000`**.
2. In Eclipse: **File → Open Projects from File System...** → **Directory...** → select `/Users/chaitanya/eclipse-workspace/TadkaFlowTesting` → **Finish**.
3. Right-click `TadkaFlowTesting` → **Maven → Update Project...** → **OK**.
4. Right-click `src/test/resources/testng.xml` → **Run As → TestNG Suite**.
