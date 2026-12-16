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

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import com.microsoft.playwright.Download;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.options.AriaRole;

/**
 * The files of an answer : upload, save, read and download, complete again, replace, save as a draft, several files in a field.
 */
@EnabledIf("io.vertigo.easyforms.ui.AbstractEasyFormsUiTest#hasDatabase") // run on demand, see AbstractEasyFormsUiTest
public final class EasyFormsFilesUiTest extends AbstractEasyFormsUiTest {

	@Test
	void uploadedFileIsSavedThenDownloaded() throws Exception {
		createDemande("Les amis du parc", "statuts.txt", "Statuts des amis du parc");
		assertThat(link("statuts.txt")).isVisible();
		Assertions.assertEquals("Statuts des amis du parc", download(link("statuts.txt")));
	}

	@Test
	void savedFileIsKeptWhenTheDemandeIsCompleted() throws Exception {
		createDemande("Club de lecture", "statuts-club.txt", "Statuts du club");
		link("Compléter la demande").click();
		page.waitForURL(EDIT_PAGE);
		assertThat(uploadedFile("statuts-club.txt")).isVisible();
		page.getByLabel("Courriel").fill("contact@club-lecture.fr");
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		assertThat(page.getByText("contact@club-lecture.fr")).isVisible();
		Assertions.assertEquals("Statuts du club", download(link("statuts-club.txt")));
	}

	@Test
	void removedFileIsReplaced() throws Exception {
		createDemande("Atelier vélo", "statuts-v1.txt", "Statuts version 1");
		link("Compléter la demande").click();
		page.waitForURL(EDIT_PAGE);
		uploadedFileButton("statuts-v1.txt", "Supprimer").click();
		assertThat(uploadedFile("statuts-v1.txt")).hasCount(0);
		upload("statuts", "statuts-v2.txt", "Statuts version 2");
		assertThat(uploadedFile("statuts-v2.txt")).isVisible();
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		assertThat(link("statuts-v1.txt")).hasCount(0);
		Assertions.assertEquals("Statuts version 2", download(link("statuts-v2.txt")));
	}

	@Test
	void draftKeepsTheUploadedFile() throws Exception {
		open(NEW_DEMANDE);
		upload("statuts", "statuts-brouillon.txt", "Statuts en brouillon");
		assertThat(uploadedFile("statuts-brouillon.txt")).isVisible();
		// the name of the association is missing : the application is refused, the draft is saved
		button("Enregistrer").click();
		assertThat(page.locator(".q-field--error").filter(new Locator.FilterOptions().setHasText("Nom de l'association")))
				.containsText("Le champ doit être renseigné");
		assertThat(uploadedFile("statuts-brouillon.txt")).isVisible();
		button("Enregistrer le brouillon").click();
		page.waitForURL(EDIT_PAGE);
		assertThat(uploadedFile("statuts-brouillon.txt")).isVisible();
		page.getByLabel("Nom de l'association").fill("Jardins partagés");
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		Assertions.assertEquals("Statuts en brouillon", download(link("statuts-brouillon.txt")));
	}

	@Test
	void severalFilesAreSavedInAField() throws Exception {
		open(NEW_DEMANDE);
		page.getByLabel("Nom de l'association").fill("Chorale du quartier");
		upload("statuts", "statuts-chorale.txt", "Statuts de la chorale");
		assertThat(uploadedFile("statuts-chorale.txt")).isVisible();
		upload("justificatifs", "budget.txt", "Budget prévisionnel");
		assertThat(uploadedFile("budget.txt")).isVisible();
		upload("justificatifs", "bilan.txt", "Bilan de l'année");
		assertThat(uploadedFile("bilan.txt")).isVisible();
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		Assertions.assertEquals("Budget prévisionnel", download(link("budget.txt")));
		Assertions.assertEquals("Bilan de l'année", download(link("bilan.txt")));
	}

	@Test
	void fileOfAnotherTypeIsRefused() {
		open(NEW_DEMANDE);
		upload("statuts", "statuts.docx", "Statuts au format Word");
		assertNotified("Seuls les fichiers de type '.txt, .pdf' sont acceptés");
		assertThat(uploadedFile("statuts.docx")).hasCount(0);
	}

	@Test
	void fileOverTheMaximumIsShownInError() throws Exception {
		open(NEW_DEMANDE);
		page.getByLabel("Nom de l'association").fill("Troupe de théâtre");
		upload("statuts", "statuts-1.txt", "Premiers statuts");
		assertThat(uploadedFile("statuts-1.txt")).isVisible();
		upload("statuts", "statuts-2.txt", "Seconds statuts");
		// the file is added, the field shows the error until a file is removed
		final Locator statutsField = page.locator("label.q-field[for$='_pieces_statuts_input']");
		assertThat(statutsField).hasAttribute("aria-invalid", "true");
		assertThat(statutsField.locator(".q-field__messages")).hasText("Le champ peut contenir au maximum 1 document");
		uploadedFileButton("statuts-2.txt", "Supprimer").click();
		assertThat(statutsField).hasAttribute("aria-invalid", "false");
		button("Enregistrer").click();
		page.waitForURL(READ_PAGE);
		assertThat(link("statuts-2.txt")).hasCount(0);
		Assertions.assertEquals("Premiers statuts", download(link("statuts-1.txt")));
	}

	@Test
	void uploadedFileIsDownloadedFromTheForm() throws Exception {
		// the first page of a session : the session is kept by a cookie only, the urls of the page are the same as on the next pages
		open(NEW_DEMANDE);
		upload("statuts", "statuts-apercu.txt", "Statuts relus avant l'envoi");
		Assertions.assertEquals("Statuts relus avant l'envoi", download(uploadedFileButton("statuts-apercu.txt", "Télécharger")));
	}

	private Locator uploadedFileButton(final String fileName, final String buttonName) {
		return uploadedFile(fileName).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(buttonName));
	}

	/**
	 * @param trigger the link or the button downloading the file
	 * @return the content downloaded
	 */
	private String download(final Locator trigger) throws Exception {
		final Download download = page.waitForDownload(trigger::click);
		return Files.readString(download.path(), StandardCharsets.UTF_8);
	}
}
