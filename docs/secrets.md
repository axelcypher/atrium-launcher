# Secrets und Variablen

Werte stehen nie im Repo, nur Name und Vault-Ort. Gesetzt werden sie als Repo-Secrets, gesichert im
Vault (Mount `apps`), Eintrag `server/atrium-launcher/android`.

| Name | Art | Vault (Mount apps) | Zweck |
| --- | --- | --- | --- |
| `ANDROID_KEYSTORE_BASE64` | Secret | `server/atrium-launcher/android#ANDROID_KEYSTORE_BASE64` | Release-Keystore (PKCS12), Base64 |
| `ANDROID_KEYSTORE_PASSWORD` | Secret | `server/atrium-launcher/android#ANDROID_KEYSTORE_PASSWORD` | Passwort des Keystores |
| `ANDROID_KEY_ALIAS` | Secret | `server/atrium-launcher/android#ANDROID_KEY_ALIAS` | Alias des Schlüssels |
| `ANDROID_KEY_PASSWORD` | Secret | `server/atrium-launcher/android#ANDROID_KEY_PASSWORD` | Passwort des Schlüssels |
| – | nur Vault | `server/atrium-launcher/android#ANDROID_KEYSTORE_SHA256` | SHA-256 der Keystore-Datei zur Prüfung beim Wiederherstellen |

## Signierschlüssel

- RSA 4096, PKCS12. Er liegt außerhalb jedes Repos auf dem PC des Auftraggebers und im Vault.
- **Nie tauschen:** Mit einem anderen Schlüssel nimmt das installierte Atrium keine Updates mehr an,
  dann muss es neu installiert werden (Einstellungen der App gehen dabei verloren).
- Stand: angelegt am 11.12.2026 (gültig bis 2126), die vier Repo-Secrets sind gesetzt. Der
  Vault-Eintrag folgt; bis dahin liegt die einzige Sicherung auf dem PC des Auftraggebers.
