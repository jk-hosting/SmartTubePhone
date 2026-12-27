# Security

## Reporting a problem

Please report security problems privately: **Security → Report a vulnerability** in this repository, not a
public issue. Fixes go into the latest version only.

## Checking a download

Official APKs are only published on this repository's [Releases](../../releases) page. Every one is signed
with the same key, whose certificate has this SHA-256 fingerprint:

```
FB:B4:52:D8:A4:84:7E:8F:B4:01:92:7A:D9:60:DA:B5:BE:94:7F:ED:8E:D5:43:36:9F:0E:AC:E3:42:56:B9:95
```

To check an APK with the Android SDK's build tools:

```bash
apksigner verify --print-certs SmartTubePhone-<version>-arm64.apk
```

GitHub also lists the SHA-256 of each file on the release page.
