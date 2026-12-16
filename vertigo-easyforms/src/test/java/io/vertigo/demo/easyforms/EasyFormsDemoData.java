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
package io.vertigo.demo.easyforms;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import io.vertigo.core.lang.Assertion;
import io.vertigo.datamodel.data.model.UID;
import io.vertigo.easyforms.domain.EasyForm;
import io.vertigo.easyforms.runner.model.template.AbstractEasyFormsTemplateItem;
import io.vertigo.easyforms.runner.model.template.EasyFormsTemplate;
import io.vertigo.easyforms.runner.model.template.EasyFormsTemplateSection;
import io.vertigo.easyforms.runner.model.template.item.EasyFormsTemplateItemBlock;
import io.vertigo.easyforms.runner.model.template.item.EasyFormsTemplateItemField;
import io.vertigo.easyforms.runner.model.template.item.EasyFormsTemplateItemStatic;
import io.vertigo.easyforms.runner.pack.provider.FieldTypeDefinitionProvider.FieldTypeEnum;
import io.vertigo.easyforms.runner.pack.provider.uicomponent.FileUiComponent;
import io.vertigo.easyforms.runner.pack.provider.uicomponent.RadioCheckUiComponent;
import io.vertigo.easyforms.runner.suppliers.IEasyFormsUiComponentDefinitionSupplier;

/**
 * Data of the demo, created at startup : the form of a grant application of an association, the form of the registration of a volunteer.
 */
public final class EasyFormsDemoData {
	/** Files accepted by the field of the statutes. */
	private static final String STATUTS_EXTENSIONS = ".txt, .pdf";

	private static UID<EasyForm> demandeFormUid;
	private static UID<EasyForm> inscriptionFormUid;

	private EasyFormsDemoData() {
		//private
	}

	/**
	 * @return the form of the grant applications, created at startup
	 */
	public static UID<EasyForm> demandeFormUid() {
		Assertion.check().isNotNull(demandeFormUid, "The form of the demo is created at startup");
		return demandeFormUid;
	}

	/**
	 * @param formUid the form of the grant applications, created at startup
	 */
	public static void setDemandeFormUid(final UID<EasyForm> formUid) {
		demandeFormUid = formUid;
	}

	/**
	 * @return the form of the registrations of volunteers (without section), created at startup
	 */
	public static UID<EasyForm> inscriptionFormUid() {
		Assertion.check().isNotNull(inscriptionFormUid, "The form of the demo is created at startup");
		return inscriptionFormUid;
	}

	/**
	 * @param formUid the form of the registrations of volunteers, created at startup
	 */
	public static void setInscriptionFormUid(final UID<EasyForm> formUid) {
		inscriptionFormUid = formUid;
	}

	/**
	 * @return the template of the registrations of volunteers : a form without section (its only section has no code)
	 */
	public static EasyFormsTemplate inscriptionTemplate() {
		return new EasyFormsTemplate(List.of(new EasyFormsTemplateSection(null, null, null, List.of(
				new EasyFormsTemplateItemField("nom", FieldTypeEnum.LABEL).withLabel(fr("Nom du bénévole")).withMandatory(),
				new EasyFormsTemplateItemField("courriel", FieldTypeEnum.EMAIL).withLabel(fr("Courriel"))))));
	}

	/**
	 * @return the template of the grant applications : the association, its project, its supporting documents
	 */
	public static EasyFormsTemplate demandeTemplate() {
		final List<AbstractEasyFormsTemplateItem> association = List.of(
				new EasyFormsTemplateItemStatic(fr("<p>Les informations de l'association qui porte la demande.</p>")),
				new EasyFormsTemplateItemField("nom", FieldTypeEnum.LABEL).withLabel(fr("Nom de l'association")).withMandatory(),
				new EasyFormsTemplateItemField("courriel", FieldTypeEnum.EMAIL).withLabel(fr("Courriel")),
				new EasyFormsTemplateItemField("telephone", FieldTypeEnum.PHONE).withLabel(fr("Téléphone")),
				new EasyFormsTemplateItemField("codePostal", FieldTypeEnum.POSTAL_CODE).withLabel(fr("Code postal")),
				new EasyFormsTemplateItemField("dateCreation", FieldTypeEnum.DATE).withLabel(fr("Date de création")));
		final List<AbstractEasyFormsTemplateItem> projet = List.of(
				new EasyFormsTemplateItemField("intitule", FieldTypeEnum.LABEL).withLabel(fr("Intitulé du projet")),
				new EasyFormsTemplateItemField("description", FieldTypeEnum.TEXT).withLabel(fr("Description")),
				new EasyFormsTemplateItemField("domaine", FieldTypeEnum.CUSTOM_LIST_SELECT).withLabel(fr("Domaine"))
						.withParameters(Map.of(IEasyFormsUiComponentDefinitionSupplier.CUSTOM_LIST_ARG_NAME,
								choices("SPORT", "Sport", "CULTURE", "Culture", "SOLIDARITE", "Solidarité"))),
				new EasyFormsTemplateItemField("publics", FieldTypeEnum.CUSTOM_LIST_CHECKBOX).withLabel(fr("Publics visés"))
						.withParameters(Map.of(RadioCheckUiComponent.LAYOUT, RadioCheckUiComponent.VALUE_HORIZONTAL,
								IEasyFormsUiComponentDefinitionSupplier.CUSTOM_LIST_ARG_NAME,
								choices("ENFANTS", "Enfants", "ADULTES", "Adultes", "SENIORS", "Seniors"))),
				new EasyFormsTemplateItemField("montant", FieldTypeEnum.AMOUNT).withLabel(fr("Montant demandé")),
				new EasyFormsTemplateItemField("participants", FieldTypeEnum.COUNT).withLabel(fr("Nombre de participants")),
				new EasyFormsTemplateItemField("premiereDemande", FieldTypeEnum.YES_NO).withLabel(fr("Première demande")),
				// shown when it is not the first application
				new EasyFormsTemplateItemBlock("#projet.premiereDemande# = false", List.of(
						new EasyFormsTemplateItemField("montantPrecedent", FieldTypeEnum.AMOUNT).withLabel(fr("Montant obtenu l'an dernier")))));
		final List<AbstractEasyFormsTemplateItem> pieces = List.of(
				new EasyFormsTemplateItemField("statuts", FieldTypeEnum.FILE).withLabel(fr("Statuts de l'association")).withMandatory()
						.withMaxItems(1)
						.withParameters(Map.of(FileUiComponent.ACCEPT, STATUTS_EXTENSIONS)),
				new EasyFormsTemplateItemField("justificatifs", FieldTypeEnum.FILE).withLabel(fr("Autres justificatifs"))
						.withMaxItems(3));
		return new EasyFormsTemplate(List.of(
				new EasyFormsTemplateSection("association", fr("Association"), null, association),
				new EasyFormsTemplateSection("projet", fr("Projet"), null, projet),
				new EasyFormsTemplateSection("pieces", fr("Pièces justificatives"), null, pieces)));
	}

	private static Map<String, String> fr(final String label) {
		return Map.of("fr", label);
	}

	/**
	 * @param valuesAndLabels the value then the label of each choice
	 * @return the choices of a custom list
	 */
	private static List<Map<String, Object>> choices(final String... valuesAndLabels) {
		final List<Map<String, Object>> choices = new ArrayList<>();
		for (int i = 0; i < valuesAndLabels.length; i += 2) {
			choices.add(Map.of("value", valuesAndLabels[i], "label", fr(valuesAndLabels[i + 1])));
		}
		return choices;
	}
}
