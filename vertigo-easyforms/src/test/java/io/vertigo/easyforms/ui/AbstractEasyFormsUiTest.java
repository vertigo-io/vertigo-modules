/*
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2026, Vertigo.io, team@vertigo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.vertigo.easyforms.ui;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.assertions.PlaywrightAssertions;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.FilePayload;

import io.vertigo.demo.easyforms.EasyFormsDemoServer;
import io.vertigo.demo.easyforms.boot.EasyFormsDemoJdbcParamPlugin;

/**
 * UI tests of easyforms on the demo (grant applications of associations), in Chromium.
 * Run on demand, as the other UI tests of Vertigo : enabled by EASYFORMS_UI_TEST_JDBC_URL (env or system property), the PostgreSQL of the demo.
 * The demo starts once for the run, Playwright downloads its Chromium on the first run.
 * Every test fails on a javascript error, a console error or an http error (except 422, an input refused).
 */
abstract class AbstractEasyFormsUiTest {
	/** A new grant application. */
	protected static final String NEW_DEMANDE = "/demande/";
	/** The read page of an application. */
	protected static final Pattern READ_PAGE = Pattern.compile(".*/demande/\\d+$");
	/** The page to complete an application. */
	protected static final Pattern EDIT_PAGE = Pattern.compile(".*/demande/\\d+/edition$");

	private static Playwright playwright;
	private static Browser browser;

	private BrowserContext context;
	protected Page page;
	private final List<String> errors = new ArrayList<>();

	/**
	 * @return true if the PostgreSQL of the demo is given (env or system property EASYFORMS_UI_TEST_JDBC_URL) : the tests are run
	 */
	static boolean hasDatabase() {
		return EasyFormsDemoJdbcParamPlugin.hasJdbcUrl();
	}

	@BeforeAll
	static void startDemo() throws Exception {
		// the browser first : the demo recreates its schema at start
		playwright = Playwright.create();
		browser = playwright.chromium().launch();
		PlaywrightAssertions.setDefaultAssertionTimeout(10_000);
		EasyFormsDemoServer.startOnce();
	}

	/**
	 * Starts the demo to navigate on it by hand (Run As > Java Application), until stopped : http://localhost:18091/demo/demande/
	 * @param args none
	 */
	public static void main(final String[] args) throws Exception {
		// the local PostgreSQL of the UI tests, shared with the ones of vertigo-planning (its own schema) : (docker run -d --name vertigo-planning-uitest-pg -p 55432:5432 -e POSTGRES_PASSWORD=postgres postgres:14)
		System.setProperty("EASYFORMS_UI_TEST_JDBC_URL", "jdbc:postgresql://localhost:55432/postgres?user=postgres&password=postgres");
		EasyFormsDemoServer.main(args);
	}

	@AfterAll
	static void closeBrowser() {
		if (playwright != null) { // null when the browser didn't start
			playwright.close();
			playwright = null;
		}
	}

	@BeforeEach
	void openPage() {
		context = browser.newContext(new Browser.NewContextOptions().setLocale("fr-FR").setViewportSize(1600, 1000).setAcceptDownloads(true));
		context.setDefaultTimeout(10_000);
		page = context.newPage();
		page.onPageError(error -> errors.add("javascript error : " + error));
		page.onConsoleMessage(message -> {
			// a failed resource is checked on the responses (a refused input answers 422, logged by the browser)
			if ("error".equals(message.type()) && !message.text().startsWith("Failed to load resource")) {
				errors.add("console error : " + message.text());
			}
		});
		page.onResponse(response -> {
			// 422 : an input refused by the server, shown to the user
			if (response.status() >= 400 && response.status() != 422) {
				errors.add("http error " + response.status() + " : " + response.url());
			}
		});
	}

	@AfterEach
	void checkNoError() {
		if (context != null) { // null when openPage failed : its error is the one to read
			context.close();
		}
		Assertions.assertTrue(errors.isEmpty(), () -> String.join("\n", errors));
	}

	/**
	 * Opens a page of the demo.
	 * @param path the page path
	 */
	protected void open(final String path) {
		final var response = page.navigate(EasyFormsDemoServer.baseUrl() + path);
		Assertions.assertEquals(200, response.status(), path);
		assertNoRawMessageKey(path, response.text());
	}

	/**
	 * No raw message key in the html rendered by the server (??key_locale?? of Thymeleaf, &lt;&lt;fr:KEY&gt;&gt; of Vertigo) : every message is found.
	 * @param path the page
	 * @param html its html
	 */
	protected static void assertNoRawMessageKey(final String path, final String html) {
		final Matcher rawKey = Pattern.compile("\\?\\?[\\w.$-]+\\?\\?|(<<|&lt;&lt;)[a-z]{2}:\\w").matcher(html);
		Assertions.assertFalse(rawKey.find(), () -> path + " holds a raw message key : " + rawKey.group());
	}

	protected Locator button(final String name) {
		return page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(name).setExact(true));
	}

	protected void assertNotified(final String message) {
		PlaywrightAssertions.assertThat(page.locator(".q-notification").filter(new Locator.FilterOptions().setHasText(message))).isVisible();
	}

	protected Locator link(final String name) {
		return page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName(name).setExact(true));
	}

	/**
	 * @param label the label of a field
	 * @return the field, read only : its label and its value
	 */
	protected Locator readField(final String label) {
		return page.locator("label.q-field").filter(new Locator.FilterOptions().setHas(page.getByText(label, new Page.GetByTextOptions().setExact(true))));
	}

	/**
	 * @param label the label of a field
	 * @return the message of the field, under the input (its error)
	 */
	protected Locator fieldMessage(final String label) {
		return page.locator("label.q-field").filter(new Locator.FilterOptions().setHasText(label)).locator(".q-field__messages");
	}

	/**
	 * Creates an application with its statutes, as the user does : the new application, its name, the file, then saved.
	 * The read page of the application is shown.
	 */
	protected void createDemande(final String nom, final String statutsFileName, final String statutsContent) {
		open(NEW_DEMANDE);
		page.getByLabel("Nom de l'association").fill(nom);
		upload("statuts", statutsFileName, statutsContent);
		PlaywrightAssertions.assertThat(uploadedFile(statutsFileName)).isVisible();
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
	}

	/**
	 * Uploads a file in a file field of the section "pieces", as the user does (the file input of the uploader).
	 * @param fieldCode the code of the field
	 * @param fileName the name of the file
	 * @param content the content of the file
	 */
	protected void upload(final String fieldCode, final String fileName, final String content) {
		page.locator("input[type=file][id$='_pieces_" + fieldCode + "_input']")
				.setInputFiles(new FilePayload(fileName, "text/plain", content.getBytes(StandardCharsets.UTF_8)));
	}

	/**
	 * @param fileName the name of the file
	 * @return the file in an uploader : its name and its actions
	 */
	protected Locator uploadedFile(final String fileName) {
		return page.getByRole(AriaRole.TOOLBAR, new Page.GetByRoleOptions().setName(fileName).setExact(true));
	}

	/**
	 * @param locator the part of the page
	 * @return the buttons without an accessible name in this part, as written by the accessibility tree
	 */
	protected static List<String> unnamedButtons(final Locator locator) {
		return locator.ariaSnapshot().lines()
				.filter(line -> line.trim().matches("- button( \\[[^\\]]+\\])*:?")) // no name, maybe states as [disabled]
				.toList();
	}
}
