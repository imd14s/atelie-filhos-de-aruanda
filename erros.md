  1) [chromium] › tests-e2e/settings-pages.spec.ts:359:7 › Dashboard Phase 4: Settings Auxiliary Pages - DDT Pattern › Audit Log Page › AuditLog AL02: Filter by log type 

    Error: locator.selectOption: Error: Element is not a <select> element
    Call log:
      - waiting for locator('select, input[type="date"]').first()
        - locator resolved to <input value="" type="date" class="p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500"/>
      - attempting select option action
        - waiting for element to be visible and enabled


      366 |           
      367 |           if (await filterSelect.isVisible()) {
    > 368 |             await filterSelect.selectOption({ index: 1 });
          |                                ^
      369 |             await page.waitForTimeout(500);
      370 |           }
      371 |         }
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/settings-pages.spec.ts:368:32

    attachment #1: screenshot (image/png) ────────────────
    test-results/settings-pages-Dashboard-P-728ee-Log-AL02-Filter-by-log-type-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/settings-pages-Dashboard-P-728ee-Log-AL02-Filter-by-log-type-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: locator.selectOption: Error: Element is not a <select> element
    Call log:
      - waiting for locator('select, input[type="date"]').first()
        - locator resolved to <input value="" type="date" class="p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500"/>
      - attempting select option action
        - waiting for element to be visible and enabled


      366 |           
      367 |           if (await filterSelect.isVisible()) {
    > 368 |             await filterSelect.selectOption({ index: 1 });
          |                                ^
      369 |             await page.waitForTimeout(500);
      370 |           }
      371 |         }
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/settings-pages.spec.ts:368:32

    attachment #1: screenshot (image/png) ────────────────
    test-results/settings-pages-Dashboard-P-728ee-Log-AL02-Filter-by-log-type-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/settings-pages-Dashboard-P-728ee-Log-AL02-Filter-by-log-type-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/settings-pages-Dashboard-P-728ee-Log-AL02-Filter-by-log-type-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/settings-pages-Dashboard-P-728ee-Log-AL02-Filter-by-log-type-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: locator.selectOption: Error: Element is not a <select> element
    Call log:
      - waiting for locator('select, input[type="date"]').first()
        - locator resolved to <input value="" type="date" class="p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500"/>
      - attempting select option action
        - waiting for element to be visible and enabled


      366 |           
      367 |           if (await filterSelect.isVisible()) {
    > 368 |             await filterSelect.selectOption({ index: 1 });
          |                                ^
      369 |             await page.waitForTimeout(500);
      370 |           }
      371 |         }
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/settings-pages.spec.ts:368:32

    attachment #1: screenshot (image/png) ────────────────
    test-results/settings-pages-Dashboard-P-728ee-Log-AL02-Filter-by-log-type-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/settings-pages-Dashboard-P-728ee-Log-AL02-Filter-by-log-type-chromium-retry2/error-context.md

  2) [chromium] › tests-e2e/settings-pages.spec.ts:359:7 › Dashboard Phase 4: Settings Auxiliary Pages - DDT Pattern › Audit Log Page › AuditLog AL03: Filter with invalid date range 

    Error: locator.selectOption: Error: Element is not a <select> element
    Call log:
      - waiting for locator('select, input[type="date"]').first()
        - locator resolved to <input value="" type="date" class="p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500"/>
      - attempting select option action
        - waiting for element to be visible and enabled


      366 |           
      367 |           if (await filterSelect.isVisible()) {
    > 368 |             await filterSelect.selectOption({ index: 1 });
          |                                ^
      369 |             await page.waitForTimeout(500);
      370 |           }
      371 |         }
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/settings-pages.spec.ts:368:32

    attachment #1: screenshot (image/png) ────────────────
    test-results/settings-pages-Dashboard-P-ca807-ter-with-invalid-date-range-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/settings-pages-Dashboard-P-ca807-ter-with-invalid-date-range-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Error: locator.selectOption: Error: Element is not a <select> element
    Call log:
      - waiting for locator('select, input[type="date"]').first()
        - locator resolved to <input value="" type="date" class="p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500"/>
      - attempting select option action
        - waiting for element to be visible and enabled


      366 |           
      367 |           if (await filterSelect.isVisible()) {
    > 368 |             await filterSelect.selectOption({ index: 1 });
          |                                ^
      369 |             await page.waitForTimeout(500);
      370 |           }
      371 |         }
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/settings-pages.spec.ts:368:32

    attachment #1: screenshot (image/png) ────────────────
    test-results/settings-pages-Dashboard-P-ca807-ter-with-invalid-date-range-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/settings-pages-Dashboard-P-ca807-ter-with-invalid-date-range-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/settings-pages-Dashboard-P-ca807-ter-with-invalid-date-range-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/settings-pages-Dashboard-P-ca807-ter-with-invalid-date-range-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Error: locator.selectOption: Error: Element is not a <select> element
    Call log:
      - waiting for locator('select, input[type="date"]').first()
        - locator resolved to <input value="" type="date" class="p-2 border rounded-lg bg-white text-sm outline-none focus:ring-2 focus:ring-indigo-500"/>
      - attempting select option action
        - waiting for element to be visible and enabled


      366 |           
      367 |           if (await filterSelect.isVisible()) {
    > 368 |             await filterSelect.selectOption({ index: 1 });
          |                                ^
      369 |             await page.waitForTimeout(500);
      370 |           }
      371 |         }
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/settings-pages.spec.ts:368:32

    attachment #1: screenshot (image/png) ────────────────
    test-results/settings-pages-Dashboard-P-ca807-ter-with-invalid-date-range-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/settings-pages-Dashboard-P-ca807-ter-with-invalid-date-range-chromium-retry2/error-context.md

  3) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW01: Complete setup with valid store name 

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        107 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-23ec4-setup-with-valid-store-name-chromium-retry2/error-context.md

  4) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW02: Complete setup with full data 

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        107 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a2ba1-mplete-setup-with-full-data-chromium-retry2/error-context.md

  5) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW03: Setup with minimum valid name (3 chars) 

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-e8121-minimum-valid-name-3-chars--chromium-retry2/error-context.md

  6) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW04: Setup with very long name 

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        107 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      123 |         
      124 |         if (scenario.expectedResult === 'success') {
    > 125 |           await nextBtn.click();
          |                         ^
      126 |           await page.waitForTimeout(1500);
      127 |           
      128 |           // Verify navigation to step 2 - check URL or page content
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:125:25

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a844b-4-Setup-with-very-long-name-chromium-retry2/error-context.md

  7) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW10: Navigate to step 2 with valid data 

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      141 |       } else if (scenario.step === 2) {
      142 |         await fillStep1Data(page, { name: scenario.inputData.name || 'Loja Teste' });
    > 143 |         await nextBtn.click();
          |                       ^
      144 |         await page.waitForTimeout(500);
      145 |         
      146 |         await fillStep2Data(page, scenario.inputData);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:143:23

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        107 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      141 |       } else if (scenario.step === 2) {
      142 |         await fillStep1Data(page, { name: scenario.inputData.name || 'Loja Teste' });
    > 143 |         await nextBtn.click();
          |                       ^
      144 |         await page.waitForTimeout(500);
      145 |         
      146 |         await fillStep2Data(page, scenario.inputData);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:143:23

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      141 |       } else if (scenario.step === 2) {
      142 |         await fillStep1Data(page, { name: scenario.inputData.name || 'Loja Teste' });
    > 143 |         await nextBtn.click();
          |                       ^
      144 |         await page.waitForTimeout(500);
      145 |         
      146 |         await fillStep2Data(page, scenario.inputData);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:143:23

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-2278e-e-to-step-2-with-valid-data-chromium-retry2/error-context.md

  8) [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW11: Step 2 with empty city 

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      141 |       } else if (scenario.step === 2) {
      142 |         await fillStep1Data(page, { name: scenario.inputData.name || 'Loja Teste' });
    > 143 |         await nextBtn.click();
          |                       ^
      144 |         await page.waitForTimeout(500);
      145 |         
      146 |         await fillStep2Data(page, scenario.inputData);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:143:23

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        107 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      141 |       } else if (scenario.step === 2) {
      142 |         await fillStep1Data(page, { name: scenario.inputData.name || 'Loja Teste' });
    > 143 |         await nextBtn.click();
          |                       ^
      144 |         await page.waitForTimeout(500);
      145 |         
      146 |         await fillStep2Data(page, scenario.inputData);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:143:23

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        108 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      141 |       } else if (scenario.step === 2) {
      142 |         await fillStep1Data(page, { name: scenario.inputData.name || 'Loja Teste' });
    > 143 |         await nextBtn.click();
          |                       ^
      144 |         await page.waitForTimeout(500);
      145 |         
      146 |         await fillStep2Data(page, scenario.inputData);
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:143:23

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-a8eb0-SW11-Step-2-with-empty-city-chromium-retry2/error-context.md

  9) [chromium] › tests-e2e/setup.spec.ts:219:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard: Back button functionality on step 2 

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        112 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      224 |     
      225 |     const nextBtn = page.getByRole('button', { name: /Próximo|Avançar/i });
    > 226 |     await nextBtn.click();
          |                   ^
      227 |     await page.waitForTimeout(500);
      228 |     
      229 |     const backBtn = page.getByRole('button', { name: /Voltar|Back/i });
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:226:19

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium/error-context.md

    Retry #1 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        111 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      224 |     
      225 |     const nextBtn = page.getByRole('button', { name: /Próximo|Avançar/i });
    > 226 |     await nextBtn.click();
          |                   ^
      227 |     await page.waitForTimeout(500);
      228 |     
      229 |     const backBtn = page.getByRole('button', { name: /Voltar|Back/i });
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:226:19

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry1/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry1/error-context.md

    attachment #3: trace (application/zip) ───────────────
    test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry1/trace.zip
    Usage:

        npx playwright show-trace test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry1/trace.zip

    ──────────────────────────────────────────────────────

    Retry #2 ─────────────────────────────────────────────

    Test timeout of 60000ms exceeded.

    Error: locator.click: Test timeout of 60000ms exceeded.
    Call log:
      - waiting for getByRole('button', { name: /Próximo|Avançar/i })
        - locator resolved to <button disabled class="bg-indigo-600 text-white px-8 py-2 rounded-lg flex items-center gap-2 hover:bg-indigo-700 disabled:opacity-50 disabled:cursor-not-allowed">…</button>
      - attempting click action
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
        - waiting 20ms
        2 × waiting for element to be visible, enabled and stable
          - element is not enabled
        - retrying click action
          - waiting 100ms
        112 × waiting for element to be visible, enabled and stable
            - element is not enabled
          - retrying click action
            - waiting 500ms


      224 |     
      225 |     const nextBtn = page.getByRole('button', { name: /Próximo|Avançar/i });
    > 226 |     await nextBtn.click();
          |                   ^
      227 |     await page.waitForTimeout(500);
      228 |     
      229 |     const backBtn = page.getByRole('button', { name: /Voltar|Back/i });
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/setup.spec.ts:226:19

    attachment #1: screenshot (image/png) ────────────────
    test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry2/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/setup-Dashboard-Phase-4-Se-89816-ton-functionality-on-step-2-chromium-retry2/error-context.md

  10) [chromium] › tests-e2e/affiliates.spec.ts:147:5 › Affiliate Management - DDT Pattern › AFL Metrics AFL20: Metrics display correct values (not NaN) 

    Error: expect(locator).toBeVisible() failed

    Locator: getByTestId('affiliates-metrics-loaded')
    Expected: visible
    Timeout: 10000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 10000ms
      - waiting for getByTestId('affiliates-metrics-loaded')
        - waiting for" http://localhost:3000/login" navigation to finish...
        - navigated to "http://localhost:3000/login"


      149 |
      150 |       const metricsCards = page.getByTestId('affiliates-metrics-loaded');
    > 151 |       await expect(metricsCards).toBeVisible({ timeout: 10000 });
          |                                  ^
      152 |     });
      153 |   }
      154 |
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/affiliates.spec.ts:151:34

    attachment #1: screenshot (image/png) ────────────────
    test-results/affiliates-Affiliate-Manag-27de3-lay-correct-values-not-NaN--chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/affiliates-Affiliate-Manag-27de3-lay-correct-values-not-NaN--chromium/error-context.md

  11) [chromium] › tests-e2e/audit.spec.ts:196:5 › Audit Log - DDT Pattern › AuditLog AUD08: Filter by date range (end date) 

    Error: expect(received).toBeTruthy()

    Received: false

      235 |           const h1Title = page.locator('h1:has-text("Auditoria")');
      236 |           const hasTitle = await h1Title.isVisible().catch(() => false);
    > 237 |           expect(hasTitle).toBeTruthy();
          |                            ^
      238 |         }
      239 |       }
      240 |     });
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/audit.spec.ts:237:28

    attachment #1: screenshot (image/png) ────────────────
    test-results/audit-Audit-Log---DDT-Patt-2aca3-ter-by-date-range-end-date--chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/audit-Audit-Log---DDT-Patt-2aca3-ter-by-date-range-end-date--chromium/error-context.md

  12) [chromium] › tests-e2e/configs.spec.ts:97:5 › Dashboard Phase 5: Critical Configurations - DDT Pattern › Mercado Pago MP04: Invalid format credentials 

    Error: expect(locator).toBeVisible() failed

    Locator: getByTestId('payment-settings-loaded')
    Expected: visible
    Timeout: 10000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 10000ms
      - waiting for getByTestId('payment-settings-loaded')


      100 |
      101 |       // Verify page loaded correctly
    > 102 |       await expect(page.getByTestId('payment-settings-loaded')).toBeVisible({ timeout: 10000 });
          |                                                                 ^
      103 |
      104 |       // Check if form elements exist
      105 |       const hasForm = await page.locator('input, button').count() > 0;
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/configs.spec.ts:102:65

    attachment #1: screenshot (image/png) ────────────────
    test-results/configs-Dashboard-Phase-5--be7fe--Invalid-format-credentials-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/configs-Dashboard-Phase-5--be7fe--Invalid-format-credentials-chromium/error-context.md

  13) [chromium] › tests-e2e/crm.spec.ts:390:5 › Dashboard Phase 4: CRM - DDT Pattern › CRM Metrics - Dashboard › CRM02: View review metrics 

    Error: expect(received).toBeTruthy()

    Received: false

      406 |       // Either has reviews or empty state message
      407 |       const hasContent = contentText?.includes('Avaliações') || contentText?.includes('Pendente') || contentText?.includes('Aprovada') || contentText?.includes('Nenhuma');
    > 408 |       expect(hasContent).toBeTruthy();
          |                          ^
      409 |     });
      410 |   });
      411 | });
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/crm.spec.ts:408:26

    attachment #1: screenshot (image/png) ────────────────
    test-results/crm-Dashboard-Phase-4-CRM--29520-d-CRM02-View-review-metrics-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/crm-Dashboard-Phase-4-CRM--29520-d-CRM02-View-review-metrics-chromium/error-context.md

  14) [chromium] › tests-e2e/orders.spec.ts:151:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Status ST06: Attempt to cancel delivered order 

    Error: expect(locator).toBeVisible() failed

    Locator: getByTestId('orders-loaded')
    Expected: visible
    Timeout: 10000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 10000ms
      - waiting for getByTestId('orders-loaded')


      128 |     await page.goto('/orders');
      129 |     await page.waitForLoadState('networkidle');
    > 130 |     await expect(page.getByTestId('orders-loaded')).toBeVisible({ timeout: 10000 });
          |                                                     ^
      131 |   });
      132 |
      133 |   // DDT: Order Search - Matrix Execution
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:130:53

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-b08d3-t-to-cancel-delivered-order-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-b08d3-t-to-cancel-delivered-order-chromium/error-context.md

  15) [chromium] › tests-e2e/orders.spec.ts:202:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Cancel C05: Attempt to cancel delivered order 

    Error: expect(locator).toBeVisible() failed

    Locator: getByTestId('orders-loaded')
    Expected: visible
    Timeout: 10000ms
    Error: element(s) not found

    Call log:
      - Expect "toBeVisible" with timeout 10000ms
      - waiting for getByTestId('orders-loaded')


      128 |     await page.goto('/orders');
      129 |     await page.waitForLoadState('networkidle');
    > 130 |     await expect(page.getByTestId('orders-loaded')).toBeVisible({ timeout: 10000 });
          |                                                     ^
      131 |   });
      132 |
      133 |   // DDT: Order Search - Matrix Execution
        at /home/imdias/workspace/AtelieFilhosDeAruanda-/dashboard/tests-e2e/orders.spec.ts:130:53

    attachment #1: screenshot (image/png) ────────────────
    test-results/orders-Dashboard-Phase-3-O-423c8-t-to-cancel-delivered-order-chromium/test-failed-1.png
    ──────────────────────────────────────────────────────

    Error Context: test-results/orders-Dashboard-Phase-3-O-423c8-t-to-cancel-delivered-order-chromium/error-context.md

  9 failed
    [chromium] › tests-e2e/settings-pages.spec.ts:359:7 › Dashboard Phase 4: Settings Auxiliary Pages - DDT Pattern › Audit Log Page › AuditLog AL02: Filter by log type 
    [chromium] › tests-e2e/settings-pages.spec.ts:359:7 › Dashboard Phase 4: Settings Auxiliary Pages - DDT Pattern › Audit Log Page › AuditLog AL03: Filter with invalid date range 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW01: Complete setup with valid store name 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW02: Complete setup with full data 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW03: Setup with minimum valid name (3 chars) 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW04: Setup with very long name 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW10: Navigate to step 2 with valid data 
    [chromium] › tests-e2e/setup.spec.ts:113:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard SW11: Step 2 with empty city 
    [chromium] › tests-e2e/setup.spec.ts:219:3 › Dashboard Phase 4: Setup Wizard - DDT Pattern › SetupWizard: Back button functionality on step 2 
  6 flaky
    [chromium] › tests-e2e/affiliates.spec.ts:147:5 › Affiliate Management - DDT Pattern › AFL Metrics AFL20: Metrics display correct values (not NaN) 
    [chromium] › tests-e2e/audit.spec.ts:196:5 › Audit Log - DDT Pattern › AuditLog AUD08: Filter by date range (end date) 
    [chromium] › tests-e2e/configs.spec.ts:97:5 › Dashboard Phase 5: Critical Configurations - DDT Pattern › Mercado Pago MP04: Invalid format credentials 
    [chromium] › tests-e2e/crm.spec.ts:390:5 › Dashboard Phase 4: CRM - DDT Pattern › CRM Metrics - Dashboard › CRM02: View review metrics 
    [chromium] › tests-e2e/orders.spec.ts:151:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Status ST06: Attempt to cancel delivered order 
    [chromium] › tests-e2e/orders.spec.ts:202:5 › Dashboard Phase 3: Orders Flow - DDT Pattern › Order Cancel C05: Attempt to cancel delivered order 
  36 skipped
  365 passed (54.6m)
