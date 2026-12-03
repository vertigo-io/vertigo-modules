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

import io.vertigo.datamodel.data.model.UID;
import io.vertigo.demo.easyforms.domain.Demande;
import io.vertigo.demo.easyforms.domain.DemoDtDefinitions.DemandeFields;
import io.vertigo.easyforms.domain.EasyForm;
import io.vertigo.easyforms.runner.controllers.EasyFormsRunnerController;
import io.vertigo.easyforms.runner.model.template.EasyFormsData;
import io.vertigo.easyforms.runner.model.template.EasyFormsTemplate;
import io.vertigo.ui.core.ViewContext;
import io.vertigo.ui.core.ViewContextKey;
import io.vertigo.ui.impl.springmvc.argumentresolvers.ViewAttribute;
import io.vertigo.ui.impl.springmvc.controller.AbstractVSpringMvcController;

/**
 * The preview of a form designed by the user : the form as the user fills it, its answer checked then read, not saved.
 */
@Controller
@RequestMapping("/apercu")
public class ApercuController extends AbstractVSpringMvcController {
	private static final ViewContextKey<Demande> demandeKey = ViewContextKey.of("demande");
	private static final ViewContextKey<EasyFormsTemplate> modeleFormulaireKey = ViewContextKey.of("modeleFormulaire");

	@Inject
	private EasyFormsRunnerController easyFormsRunnerController;

	@GetMapping("/{efoId}")
	public void initContext(final ViewContext viewContext, @PathVariable("efoId") final Long efoId) {
		final Demande demande = new Demande();
		demande.setFormulaire(new EasyFormsData());
		easyFormsRunnerController.initEditContext(viewContext, UID.of(EasyForm.class, efoId), modeleFormulaireKey, demande.getFormulaire(), true);
		viewContext.publishDto(demandeKey, demande)
				.toModeCreate();
	}

	@PostMapping("/_check")
	public void doCheck(final ViewContext viewContext, @ViewAttribute("demande") final Demande demande,
			@ViewAttribute("modeleFormulaire") final EasyFormsTemplate modeleFormulaire) {
		easyFormsRunnerController.checkAndProcessUiFormResponse(modeleFormulaire, demande, DemandeFields.formulaire, true);
		viewContext.publishDto(demandeKey, demande)
				.toModeReadOnly();
	}
}
