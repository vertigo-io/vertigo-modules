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
package io.vertigo.demo.easyforms.controllers;

import javax.inject.Inject;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import io.vertigo.demo.easyforms.EasyFormsDemoData;
import io.vertigo.demo.easyforms.domain.Demande;
import io.vertigo.demo.easyforms.domain.DemoDtDefinitions.DemandeFields;
import io.vertigo.demo.easyforms.services.DemandeServices;
import io.vertigo.easyforms.runner.controllers.EasyFormsRunnerController;
import io.vertigo.easyforms.runner.model.template.EasyFormsData;
import io.vertigo.easyforms.runner.model.template.EasyFormsTemplate;
import io.vertigo.ui.core.ViewContext;
import io.vertigo.ui.core.ViewContextKey;
import io.vertigo.ui.impl.springmvc.argumentresolvers.ViewAttribute;
import io.vertigo.ui.impl.springmvc.controller.AbstractVSpringMvcController;

/**
 * A grant application, as a project uses easyforms : a new application, an application to complete (edit), an application read.
 * Saved with the check of its answer ; saved as a draft with the answer kept as typed, errors ignored (as an autosave).
 */
@Controller
@RequestMapping("/demande")
public class DemandeController extends AbstractVSpringMvcController {
	private static final ViewContextKey<Demande> demandeKey = ViewContextKey.of("demande");
	private static final ViewContextKey<EasyFormsTemplate> modeleFormulaireKey = ViewContextKey.of("modeleFormulaire");

	@Inject
	private EasyFormsRunnerController easyFormsRunnerController;
	@Inject
	private DemandeServices demandeServices;

	@GetMapping("/")
	public void initNewContext(final ViewContext viewContext) {
		final Demande demande = new Demande();
		demande.setTitre("Demande de subvention");
		demande.setFormulaire(new EasyFormsData());
		easyFormsRunnerController.initEditContext(viewContext, EasyFormsDemoData.demandeFormUid(), modeleFormulaireKey, demande.getFormulaire(), true);
		viewContext.publishDto(demandeKey, demande)
				.toModeCreate();
	}

	@GetMapping("/{demId}")
	public void initReadContext(final ViewContext viewContext, @PathVariable("demId") final Long demId) {
		easyFormsRunnerController.initReadContext(viewContext, EasyFormsDemoData.demandeFormUid(), modeleFormulaireKey);
		viewContext.publishDto(demandeKey, demandeServices.getDemande(demId))
				.toModeReadOnly();
	}

	@GetMapping("/{demId}/edition")
	public void initEditContext(final ViewContext viewContext, @PathVariable("demId") final Long demId) {
		final Demande demande = demandeServices.getDemande(demId);
		easyFormsRunnerController.initEditContext(viewContext, EasyFormsDemoData.demandeFormUid(), modeleFormulaireKey, demande.getFormulaire(), false);
		viewContext.publishDto(demandeKey, demande)
				.toModeEdit();
	}

	@PostMapping("/_save")
	public String doSave(@ViewAttribute("demande") final Demande demande,
			@ViewAttribute("modeleFormulaire") final EasyFormsTemplate modeleFormulaire) {
		easyFormsRunnerController.checkAndProcessUiFormResponse(modeleFormulaire, demande, DemandeFields.formulaire, true);
		return "redirect:/demande/" + demandeServices.save(demande).getDemId();
	}

	@PostMapping("/_saveDraft")
	public String doSaveDraft(@ViewAttribute("demande") final Demande demande,
			@ViewAttribute("modeleFormulaire") final EasyFormsTemplate modeleFormulaire) {
		easyFormsRunnerController.checkAndProcessUiFormResponse(modeleFormulaire, demande, DemandeFields.formulaire, false);
		return "redirect:/demande/" + demandeServices.save(demande).getDemId() + "/edition";
	}
}
