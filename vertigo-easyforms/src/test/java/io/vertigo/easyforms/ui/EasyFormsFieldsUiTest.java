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

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

/**
 * The fields of a form : the types and their formats, the checks, the custom lists, a condition, the answer read back and completed.
 */
@EnabledIf("io.vertigo.easyforms.ui.AbstractEasyFormsUiTest#hasDatabase") // run on demand, see AbstractEasyFormsUiTest
public final class EasyFormsFieldsUiTest extends AbstractEasyFormsUiTest {

	@Test
	void allFieldsAreSavedThenRead() {
		open(NEW_DEMANDE);
		fillAllFields();
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		assertThat(readField("Nom de l'association")).containsText("Les coureurs du canal");
		assertThat(readField("Courriel")).containsText("contact@coureurs-canal.fr");
		assertThat(readField("Téléphone")).containsText("+33 123456789"); // formatted
		assertThat(readField("Code postal")).containsText("75010");
		assertThat(readField("Date de création")).containsText("15/03/2012");
		assertThat(readField("Intitulé du projet")).containsText("Course solidaire");
		assertThat(readField("Description")).containsText("Une course de 10 km autour du canal.");
		assertThat(readField("Domaine")).containsText("Sport"); // the label of the choice
		assertThat(readField("Publics visés")).containsText("Adultes, Seniors");
		assertThat(readField("Montant demandé")).containsText("1 500,5"); // formatted
		assertThat(readField("Nombre de participants")).containsText("120");
		assertThat(readField("Première demande")).containsText("Non");
		assertThat(readField("Montant obtenu l'an dernier")).containsText("800");
		assertThat(readField("Autres justificatifs")).containsText("Non renseigné");
	}

	@Test
	void savedAnswerIsShownInTheFormToComplete() {
		open(NEW_DEMANDE);
		fillAllFields();
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		link("Compléter la demande").click();
		page.waitForURL(EDIT_PAGE);
		assertThat(page.getByLabel("Nom de l'association")).hasValue("Les coureurs du canal");
		assertThat(page.getByLabel("Date de création")).hasValue("15/03/2012");
		assertThat(page.getByLabel("Domaine")).hasValue("Sport");
		assertThat(page.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("Adultes"))).isChecked();
		assertThat(page.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("Enfants"))).not().isChecked();
		assertThat(page.getByRole(AriaRole.RADIO, new Page.GetByRoleOptions().setName("Non"))).isChecked();
		assertThat(page.getByLabel("Montant obtenu l'an dernier")).hasValue("800");
		// completed : the next answer replaces the previous one
		page.getByLabel("Intitulé du projet").fill("Course solidaire 2027");
		page.getByRole(AriaRole.RADIO, new Page.GetByRoleOptions().setName("Oui")).click();
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		assertThat(readField("Intitulé du projet")).containsText("Course solidaire 2027");
		assertThat(readField("Première demande")).containsText("Oui");
		assertThat(readField("Montant obtenu l'an dernier")).hasCount(0);
	}

	@Test
	void invalidValuesAreRefused() {
		open(NEW_DEMANDE);
		page.getByLabel("Nom de l'association").fill("Atelier couture");
		page.getByLabel("Courriel").fill("pas-un-courriel");
		page.getByLabel("Téléphone").fill("abc");
		page.getByLabel("Code postal").fill("7501");
		page.getByLabel("Nombre de participants").fill("-3");
		button("Enregistrer").click();
		assertThat(fieldMessage("Courriel")).hasText("L'adresse e-mail n'est pas valide");
		assertThat(fieldMessage("Téléphone")).containsText("Le numéro de téléphone est invalide");
		assertThat(fieldMessage("Code postal")).hasText("Un code postal doit comporter 5 chiffres");
		assertThat(fieldMessage("Nombre de participants")).hasText("La valeur doit être supérieure ou égale à 0");
		assertThat(fieldMessage("Statuts de l'association")).hasText("Le champ doit contenir au moins 1 document");
		// the input is kept, as typed
		assertThat(page.getByLabel("Courriel")).hasValue("pas-un-courriel");
	}

	@Test
	void conditionalFieldFollowsTheAnswer() {
		open(NEW_DEMANDE);
		final Locator montantPrecedent = page.getByLabel("Montant obtenu l'an dernier");
		assertThat(montantPrecedent).hasCount(0);
		page.getByRole(AriaRole.RADIO, new Page.GetByRoleOptions().setName("Non")).click();
		assertThat(montantPrecedent).isVisible();
		page.getByRole(AriaRole.RADIO, new Page.GetByRoleOptions().setName("Oui")).click();
		assertThat(montantPrecedent).hasCount(0);
	}

	@Test
	void staticTextIsShown() {
		open(NEW_DEMANDE);
		assertThat(page.getByText("Les informations de l'association qui porte la demande.")).isVisible();
	}

	/** Fills every field of the form, the conditional one included, and the statutes. */
	private void fillAllFields() {
		page.getByLabel("Nom de l'association").fill("Les coureurs du canal");
		page.getByLabel("Courriel").fill("contact@coureurs-canal.fr");
		page.getByLabel("Téléphone").fill("0123456789");
		page.getByLabel("Code postal").fill("75010");
		page.getByLabel("Date de création").fill("15/03/2012");
		page.getByLabel("Intitulé du projet").fill("Course solidaire");
		page.getByLabel("Description").fill("Une course de 10 km autour du canal.");
		page.getByLabel("Domaine").click();
		page.getByRole(AriaRole.OPTION, new Page.GetByRoleOptions().setName("Sport")).click();
		page.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("Adultes")).click();
		page.getByRole(AriaRole.CHECKBOX, new Page.GetByRoleOptions().setName("Seniors")).click();
		page.getByLabel("Montant demandé").fill("1500.50");
		page.getByLabel("Nombre de participants").fill("120");
		page.getByRole(AriaRole.RADIO, new Page.GetByRoleOptions().setName("Non")).click();
		page.getByLabel("Montant obtenu l'an dernier").fill("800");
		upload("statuts", "statuts.txt", "Statuts");
		assertThat(uploadedFile("statuts.txt")).isVisible();
	}
}
