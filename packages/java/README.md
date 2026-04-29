# Alumnium Java

Java client for [Alumnium](https://alumnium.ai), built to drop into JVM-based test automation frameworks (e.g. Katalon Studio).

This is a thin client that talks to the [Alumnium server](../typescript/) over HTTP. The server runs the AI agents; this library handles the driver, accessibility-tree extraction, and tool dispatch.

## Status

Phase 1 — vertical slice. Selenium only; `do` and `check` only. Not published.

## Quick start

```java
import ai.alumnium.Alumni;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;

WebDriver driver = new ChromeDriver();
driver.get("https://search.brave.com");

Alumni al = Alumni.forSelenium(driver).build();
al.doAction("type 'selenium' into the search field, then press 'Enter'");
al.check("page title contains selenium");
al.quit();
```

## Server

By default the client spawns a local Alumnium server via the `alumnium` CLI on `PATH`. To use an existing server:

```
ALUMNIUM_SERVER_URL=http://127.0.0.1:8013
```

Install the CLI globally before running:

```bash
npm install -g alumnium
# or
npx alumnium server
```

## Build

```bash
mvn package
```

## Tests

```bash
mvn test                          # unit tests only (fast, hermetic)
mvn test -Dgroups=system          # system tests — requires:
                                  #   - Chrome installed (Selenium Manager pulls chromedriver)
                                  #   - `alumnium` CLI on PATH or ALUMNIUM_SERVER_URL set
                                  #   - LLM key (default OPENAI_API_KEY)
```

### Tree parity

`src/test/resources/parity/` holds CDP fixture pairs (`*.cdp.json` and `*.expected.xml`)
used by `TreeParityTest`. The expected XML is generated from Python's reference
implementation. Regenerate after any change to the Python tree code:

```bash
python3 src/test/resources/parity/generate-expected.py
```

Commit both the `.cdp.json` fixture and its regenerated `.expected.xml`. The Java test
asserts byte-identical output — this is the regression gate that catches divergence
from the Python reference.
