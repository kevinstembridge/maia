Type: grilling
Status: resolved
Blocked by:

# How the Jira token is stored and supplied to the backend

## Question

Where does the single shared Jira email + API token live at runtime and in each environment, and who can change it? Options include Spring properties / environment variables only, a Props override (runtime-editable but masked, not encrypted at rest), or something encrypted. Cover rotation (the current token expires 2/12/27), what happens in the UI when the token is invalid or expired, and whether the system admin can change it from the UI.

## Answer

- **Where it lives:** the Jira base URL and account email are ordinary Spring properties (for example `application.yml`, overridable by environment variables). Only the API token must come from the environment or a secrets mount, for example `AMY_JIRA_API_TOKEN`. None of the three is stored in the database or editable from the UI, and Props is not used for them (Props masks secret-looking names but does not encrypt them at rest).
- **Rotation:** replace the secret and restart amy. The current token expires 2/12/27, but amy does not track expiry because the Jira API does not expose it.
- **Never leaks:** the token never appears in logs, API responses, the SignalStore or error messages. No token is ever written into the repo.
- **When Jira rejects it (401 or 403):** the backend returns one clear error, "amy can't sign in to Jira", and does not retry. Every user sees a short message that data can't be loaded and a system admin should be told. A system admin also sees the detail (status code and the configured email, never the token). The failure is logged at error level and Jira is reported as down on the health endpoint so monitoring can alert on it.
- **Left to later:** how tests get Jira data without a live token is part of the testing and deployment fog on the map.
