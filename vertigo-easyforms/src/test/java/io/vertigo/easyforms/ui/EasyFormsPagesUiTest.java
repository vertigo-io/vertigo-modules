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

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * Rendering and accessibility of the pages, without user action : the new application, the application completed, the application read,
 * and the designer of a new form (for the accessibility).
 */
@EnabledIf("io.vertigo.easyforms.ui.AbstractEasyFormsUiTest#hasDatabase") // run on demand, see AbstractEasyFormsUiTest
public final class EasyFormsPagesUiTest extends AbstractEasyFormsUiTest {
	/** A focusable or clickable element : none may contain another one (RGAA, WCAG 4.1.2). */
	private static final String INTERACTIVE = "button, a[href], input, select, textarea, [role=button], [role=link], [tabindex]:not([tabindex='-1'])";

	@Test
	void sectionsAreShownWithTheirTitle() {
		for (final String path : demandePages()) {
			open(path);
			// one level under the title of the vu:block holding the form
			for (final String section : List.of("Association", "Projet", "Pièces justificatives")) {
				assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName(section).setExact(true).setLevel(2))).isVisible();
			}
		}
	}

	@Test
	void fieldsAreNamedWithTheirLabel() {
		open(NEW_DEMANDE);
		for (final String label : List.of("Nom de l'association", "Courriel", "Téléphone", "Code postal", "Date de création",
				"Intitulé du projet", "Description", "Montant demandé", "Nombre de participants")) {
			assertThat(page.getByRole(AriaRole.TEXTBOX, new Page.GetByRoleOptions().setName(label))
					.or(page.getByRole(AriaRole.SPINBUTTON, new Page.GetByRoleOptions().setName(label)))).isVisible();
		}
		assertThat(page.getByRole(AriaRole.COMBOBOX, new Page.GetByRoleOptions().setName("Domaine").setExact(true))).isVisible();
		assertThat(page.getByRole(AriaRole.RADIOGROUP, new Page.GetByRoleOptions().setName("Première demande"))).isVisible();
		assertThat(page.getByRole(AriaRole.GROUP, new Page.GetByRoleOptions().setName("Publics visés"))).isVisible();
	}

	@Test
	void everyButtonOfTheFormHasAName() {
		for (final String path : demandePages()) {
			open(path);
			Assertions.assertEquals(List.of(), unnamedButtons(page.locator("form")), path);
		}
	}

	@Test
	void noInteractiveElementInsideAnother() {
		for (final String path : allPages()) {
			open(path);
			// a hidden element is not interactive : the native input kept by a checkbox or a radio of Quasar for the form
			final List<?> nested = (List<?>) page.evaluate("([root, selector]) => [...document.querySelectorAll(root)]"
					+ ".flatMap(rootElement => [...rootElement.querySelectorAll(selector)])"
					+ ".filter(element => element.checkVisibility())"
					+ ".filter(element => element.parentElement.closest(selector) !== null)"
					+ ".map(element => element.outerHTML.substring(0, 200))", List.of("form", INTERACTIVE));
			Assertions.assertTrue(nested.isEmpty(), () -> path + " : interactive elements inside another one : " + nested);
		}
	}

	@Test
	void noDuplicatedId() {
		for (final String path : allPages()) {
			open(path);
			final List<?> duplicatedIds = (List<?>) page.evaluate("() => [...document.querySelectorAll('[id]')].map(element => element.id)"
					+ ".filter((id, index, ids) => ids.indexOf(id) !== index)");
			Assertions.assertEquals(List.of(), duplicatedIds, path);
		}
	}

	/**
	 * @return the pages of an application, then the designer of a new form
	 */
	private List<String> allPages() {
		final List<String> allPages = new ArrayList<>(demandePages());
		allPages.add("/modele/");
		return allPages;
	}

	/**
	 * Creates an application with a file in each file field, then gives its pages.
	 * @return the new application, the application completed, the application read
	 */
	private List<String> demandePages() {
		open(NEW_DEMANDE);
		page.getByLabel("Nom de l'association").fill("Comité des fêtes");
		upload("statuts", "statuts-comite.txt", "Statuts du comité");
		assertThat(uploadedFile("statuts-comite.txt")).isVisible();
		upload("justificatifs", "budget-comite.txt", "Budget du comité");
		assertThat(uploadedFile("budget-comite.txt")).isVisible();
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		final String readPage = page.url().substring(page.url().indexOf("/demande/"));
		return List.of(NEW_DEMANDE, readPage + "/edition", readPage);
	}
}
