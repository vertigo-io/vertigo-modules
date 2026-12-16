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

import java.util.List;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

import io.vertigo.demo.easyforms.EasyFormsDemoData;

/**
 * The designer of forms : a new form, empty, a field and a section added, a field removed, a code used twice, then the form as the user fills it
 * (its preview). Each test designs its own form (a new form of the demo).
 * A form without section (one section without code, defined by the project) : filled in its preview, opened in the designer.
 */
@EnabledIf("io.vertigo.easyforms.ui.AbstractEasyFormsUiTest#hasDatabase") // run on demand, see AbstractEasyFormsUiTest
public final class EasyFormsDesignerUiTest extends AbstractEasyFormsUiTest {
	private static final String NEW_MODELE = "/modele/";
	private static final Pattern MODELE_PAGE = Pattern.compile(".*/modele/\\d+$");
	private static final Pattern PREVIEW_PAGE = Pattern.compile(".*/apercu/\\d+$");

	@Test
	void newFormIsEmptyThenSavedAndOpenedAgain() {
		open(NEW_MODELE);
		assertThat(button("Ajouter une section")).isVisible();
		assertThat(button("Ajouter un champ")).hasCount(0);
		saveModele();
		assertThat(button("Ajouter une section")).isVisible();
		assertThat(button("Ajouter un champ")).hasCount(0);
	}

	@Test
	void addedFieldIsShownInTheForm() {
		newModele();
		addField("Libellé", "nomBenevole", "Nom du bénévole", true);
		assertThat(page.getByText("Nom du bénévole (nomBenevole)")).isVisible();
		saveModele();
		assertThat(page.getByText("Nom du bénévole (nomBenevole)")).isVisible();
		preview();
		assertThat(page.getByLabel("Nom du bénévole")).isEditable();
		assertThat(page.getByLabel("Nom du bénévole")).hasAttribute("aria-required", "true");
	}

	@Test
	void everyButtonOfTheDesignerHasAName() {
		newModele();
		addField("Libellé", "nomBenevole", "Nom du bénévole", false);
		addField("Téléphone", "telephone", "Téléphone du bénévole", false);
		// the actions of the section and of its fields
		Assertions.assertEquals(List.of(), unnamedButtons(page.locator("form")));
		// the detail of a field
		button("Ajouter un champ").click();
		Assertions.assertEquals(List.of(), unnamedButtons(page.getByRole(AriaRole.DIALOG)));
	}

	@Test
	void addedSectionIsShownInTheForm() {
		newModele();
		addSection("contact", "Contact du bénévole");
		// the field in the new section : the last one
		button("Ajouter un champ").last().click();
		fillField("Email", "courriel", "Courriel du bénévole", false);
		saveModele();
		preview();
		assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setName("Contact du bénévole"))).isVisible();
		assertThat(page.getByLabel("Courriel du bénévole")).isEditable();
	}

	@Test
	void removedFieldIsNotInTheForm() {
		newModele();
		addField("Libellé", "nomBenevole", "Nom du bénévole", false);
		addField("Téléphone", "telephone", "Téléphone du bénévole", false);
		saveModele();
		page.locator(".q-item").filter(new Locator.FilterOptions().setHasText("Téléphone du bénévole"))
				.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Supprimer l'élément")).click();
		assertThat(page.getByText("Téléphone du bénévole")).hasCount(0);
		saveModele();
		preview();
		assertThat(page.getByLabel("Nom du bénévole")).isEditable();
		assertThat(page.getByLabel("Téléphone du bénévole")).hasCount(0);
	}

	@Test
	void fieldCodeIsUniqueInTheSection() {
		newModele();
		addField("Libellé", "nom", "Nom", false);
		button("Ajouter un champ").click();
		fillField("Libellé", "nom", "Nom d'usage", false);
		assertThat(page.getByRole(AriaRole.DIALOG)).containsText("Le code du champ doit être unique dans la section");
	}

	@Test
	void formWithoutSectionIsFilledThenChecked() {
		open("/apercu/" + EasyFormsDemoData.inscriptionFormUid().getId());
		assertThat(page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setLevel(2))).hasCount(0);
		page.getByLabel("Nom du bénévole").fill("Camille Martin");
		page.getByLabel("Courriel").fill("camille.martin@exemple.fr");
		button("Vérifier").click();
		assertThat(readField("Nom du bénévole")).containsText("Camille Martin");
		assertThat(readField("Courriel")).containsText("camille.martin@exemple.fr");
	}

	@Test
	void formWithoutSectionIsChecked() {
		open("/apercu/" + EasyFormsDemoData.inscriptionFormUid().getId());
		page.getByLabel("Courriel").fill("camille.martin@exemple.fr");
		button("Vérifier").click();
		assertThat(fieldMessage("Nom du bénévole")).hasText("Le champ doit être renseigné");
	}

	@Test
	void formWithoutSectionIsOpenedInTheDesigner() {
		open("/modele/" + EasyFormsDemoData.inscriptionFormUid().getId());
		assertThat(page.getByText("Nom du bénévole (nom)")).isVisible();
		assertThat(page.getByText("Courriel (courriel)")).isVisible();
	}

	@Test
	void sectionIsNotAddedToAFormWithoutSection() {
		open("/modele/" + EasyFormsDemoData.inscriptionFormUid().getId());
		button("Ajouter une section").click();
		final Locator dialog = page.getByRole(AriaRole.DIALOG);
		dialog.getByLabel("Code de la section").fill("contact");
		dialog.getByLabel("Libellé").fill("Contact du bénévole");
		dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Valider")).click();
		assertNotified("Ce formulaire est sans section : une section ne peut pas y être ajoutée");
		assertThat(page.getByText("Contact du bénévole (contact)")).hasCount(0);
	}

	/** A new form, with a first section : the fields are added in it. */
	private void newModele() {
		open(NEW_MODELE);
		addSection("general", "Informations générales");
	}

	/** Adds a section at the end of the form, as the user does : the button, the detail of the section, then validated. */
	private void addSection(final String code, final String label) {
		button("Ajouter une section").click();
		final Locator dialog = page.getByRole(AriaRole.DIALOG);
		dialog.getByLabel("Code de la section").fill(code);
		dialog.getByLabel("Libellé").fill(label);
		dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Valider")).click();
		assertThat(dialog).hasCount(0);
	}

	/**
	 * Adds a field at the end of the first section, as the user does : the button, the detail of the field, then validated.
	 */
	private void addField(final String fieldType, final String code, final String label, final boolean mandatory) {
		button("Ajouter un champ").first().click();
		fillField(fieldType, code, label, mandatory);
		assertThat(page.getByRole(AriaRole.DIALOG)).hasCount(0);
	}

	/** Fills the detail of a field, then validates it. */
	private void fillField(final String fieldType, final String code, final String label, final boolean mandatory) {
		final Locator dialog = page.getByRole(AriaRole.DIALOG);
		dialog.getByLabel("Type de champ").click();
		page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName(fieldType).setExact(true)).click();
		// the type chosen, the server proposes a code : the code is typed once proposed
		final Locator codeField = dialog.getByLabel("Code du champ");
		assertThat(codeField).not().hasValue("");
		codeField.fill(code);
		dialog.getByLabel("Libellé").fill(label);
		if (mandatory) {
			dialog.getByRole(AriaRole.SWITCH, new Locator.GetByRoleOptions().setName("Obligatoire")).click();
		}
		dialog.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Valider")).click();
	}

	private void saveModele() {
		button("Enregistrer le modèle").click();
		page.waitForURL(MODELE_PAGE);
	}

	/** The form as the user fills it. */
	private void preview() {
		link("Aperçu").click();
		page.waitForURL(PREVIEW_PAGE);
	}
}
