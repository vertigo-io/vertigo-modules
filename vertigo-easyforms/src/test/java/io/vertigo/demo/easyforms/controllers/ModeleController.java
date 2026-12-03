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

import java.util.Map;
import java.util.Optional;

import javax.inject.Inject;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import io.vertigo.datamodel.data.model.UID;
import io.vertigo.easyforms.designer.controllers.EasyFormsDesignerController;
import io.vertigo.easyforms.designer.services.EasyFormsDesignerServices;
import io.vertigo.easyforms.domain.EasyForm;
import io.vertigo.ui.core.ViewContext;
import io.vertigo.ui.impl.springmvc.controller.AbstractVSpringMvcController;

/**
 * A form designed by the user, as a project uses the designer of easyforms : a new form, then the form designed (its preview : ApercuController).
 * Its own forms : the form of the grant applications is not changed.
 */
@Controller
@RequestMapping("/modele")
public class ModeleController extends AbstractVSpringMvcController {

	@Inject
	private EasyFormsDesignerController easyFormsDesignerController;
	@Inject
	private EasyFormsDesignerServices easyFormsDesignerServices;

	/** A new form, empty : created when saved. */
	@GetMapping("/")
	public void initNewContext(final ViewContext viewContext) {
		easyFormsDesignerController.initContext(viewContext, Optional.empty(), Map.of());
		viewContext.toModeCreate();
	}

	@GetMapping("/{efoId}")
	public void initEditContext(final ViewContext viewContext, @PathVariable("efoId") final Long efoId) {
		easyFormsDesignerController.initContext(viewContext, Optional.of(UID.of(EasyForm.class, efoId)), Map.of());
		viewContext.toModeEdit();
	}

	@PostMapping("/_save")
	public String doSave(final ViewContext viewContext) {
		final EasyForm easyForm = easyFormsDesignerServices.saveForm(easyFormsDesignerController.readEasyForm(viewContext));
		return "redirect:/modele/" + easyForm.getEfoId();
	}
}
