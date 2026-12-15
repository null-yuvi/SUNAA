# SUNAA Security Policy

## Reporting a vulnerability

Please report suspected security vulnerabilities **privately** rather than opening a public GitHub issue.

Use GitHub Security Advisories:

- Repository: https://github.com/null-yuvi/SUNAA
- Private vulnerability report: https://github.com/null-yuvi/SUNAA/security/advisories/new

A private report gives maintainers an opportunity to understand, reproduce, and address the issue before technical details are published.

## What to include

A useful report should include as much of the following as you can safely provide:

- a clear description of the vulnerability;
- the affected version or commit, if known;
- affected Android versions or device conditions, if relevant;
- exact reproduction steps;
- the affected class, module, screen, service, endpoint, or dependency, if known;
- expected behavior versus observed behavior;
- screenshots, logs, stack traces, or a minimal proof of concept when they help reproduce the issue; and
- any known prerequisites or limitations.

Do not include real passwords, authentication tokens, private keys, personal data, or other secrets in a report. Redact them before submission.

## Disclosure guidance

Please give the maintainers a reasonable opportunity to investigate and prepare a fix before publicly publishing exploit details.

Coordinated disclosure is preferred. If a vulnerability is independently disclosed before a fix is available, avoid publishing credentials, active exploit infrastructure, or unnecessary personal information.

## What counts as a security issue

Examples include, but are not limited to:

- unauthorized access to user or application data;
- unintended exposure of credentials, tokens, or private information;
- privilege or permission bypasses;
- insecure handling of downloaded or cached content;
- exploitable exported Android components;
- unsafe WebView, intent, IPC, or deep-link behavior;
- dependency vulnerabilities with a meaningful security impact; and
- remote code execution or arbitrary code execution paths.

Not every crash, visual bug, broken stream, or ordinary playback failure is a security vulnerability. When the impact is unclear, a private report is still preferable to public disclosure.

## Supported baseline

SUNAA currently targets Android API 26 and newer.

Security reports should identify the tested Android version and application version whenever possible because platform behavior can differ across Android releases.

## Response and remediation

Reports are reviewed by the SUNAA maintainers. Investigation and remediation time depends on severity, reproducibility, affected versions, and the complexity of the underlying issue.

A confirmed vulnerability may result in a source fix, dependency update, configuration change, release update, or another mitigation. Release notes may summarize a security fix without publishing exploit details that would increase risk to users who have not yet updated.

## Scope and limitations

SUNAA integrates with external services and upstream libraries. A vulnerability in an external service may need to be reported to that service's maintainers as well as to SUNAA when the SUNAA integration contributes to the security impact.

The SUNAA project does not promise a fixed response or remediation time. The priority is to handle credible reports carefully and reduce user risk as quickly as practical.

## Legal and responsible research

Security research should avoid unnecessary access to third-party accounts, private information, production systems, or data that you do not own or have permission to test.

Good-faith research that follows applicable laws and avoids unnecessary harm is strongly preferred.
