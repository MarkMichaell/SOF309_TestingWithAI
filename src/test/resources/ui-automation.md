# PolyCoffee UI automation

The UI tests use TestNG and Selenium 4 with Page Object Model classes in `chez1s.assignment.ui`.

## Run

Start the deployed PolyCoffee application and its database first. The test default base URL is `http://localhost:8087/Assignment` (override with `UI_BASE_URL` or `-Dui.baseUrl=...`). Make sure this application instance uses the database containing the accounts below.

```powershell
$env:UI_MANAGER_EMAIL = 'chez1s.dev@gmail.com'
$env:UI_MANAGER_PASSWORD = Read-Host 'Enter manager password from local init.sql'
$env:UI_EMPLOYEE_EMAIL = 'balam@polycoffee.com'
$env:UI_EMPLOYEE_PASSWORD = Read-Host 'Enter employee password from local init.sql'
$env:UI_HEADLESS = 'false'
$env:UI_SLOW_MO_MS = '650'
.\mvnw.cmd test -Pui-smoke
.\mvnw.cmd test -Pui-regression
```

`ui.headless` defaults to `false`; set `UI_HEADLESS=true` (or `-Dui.headless=true`) for CI. `ui.slowMoMs` / `UI_SLOW_MO_MS` defaults to `0`; a value around `500`–`800` ms slows navigation, typing and clicks for a live demo and pauses briefly before the browser closes. Set it to `0` for normal-speed CI runs.
If role credentials are absent, the credential-dependent tests are skipped instead of failing with invalid assumptions.
Selenium Manager resolves the Chrome driver; a compatible Chrome/Chromium browser must be installed.

## Seed accounts and login failures

The checked-in `init.sql` seeds `chez1s.dev@gmail.com` as the active manager (`role=1`) and `balam@polycoffee.com` as an active employee (`role=0`, `active=1`). Read their password values from the seed file and keep them in local environment variables rather than committing credentials to documentation. If either login is rejected, verify that the deployed application's configured database was initialized from this seed and that the account remains active; the test reports the login JSP's error banner instead of timing out while waiting for a redirect.

## Registration

The current source has no registration JSP, registration servlet mapping, or registration controller method. The placeholder is therefore disabled in `RegistrationFeatureNotAvailableTest` until the feature is implemented.

## Locators to confirm against the deployed JSP

- Login URL `/auth/login`; fields `name=email` and `name=password`; submit button under `form[action$='/auth/login']`; error banner class contains `bg-red-500/10`.
- Login rejection renders the visible error banner with a class containing `bg-red-500/10`.
- The shared header (`views/common/header.jsp`) has `#userMenuWrapper` and a logout link. The POS view (`views/pos/view.jsp`) uses its own header and has no `#userMenuWrapper`; its visible logout link is `a[href$='/auth/logout']:not(.hidden)` (the manager header also contains a hidden duplicate).
- Category page `/manager/categories`; create/edit form `form[action$='/manager/categories/save']`, fields `name=name` and hidden `name=id`; list rows `tbody tr`; edit link `a[href*='?id=']`; delete link `a[href*='/manager/categories/delete?id=']` followed by the browser confirmation dialog.
- Successful login is expected to land under `/employee/pos` or `/manager/`.

These selectors match the checked-in JSP/controller routes and should be rechecked if the view markup or context path changes.
