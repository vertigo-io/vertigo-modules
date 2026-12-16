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
package io.vertigo.demo.easyforms.boot;

import javax.inject.Inject;

import io.vertigo.core.locale.LocaleManager;
import io.vertigo.core.node.component.ComponentInitializer;
import io.vertigo.demo.easyforms.EasyFormsDemoData;
import io.vertigo.easyforms.designer.services.EasyFormsDesignerServices;
import io.vertigo.easyforms.domain.EasyForm;

/**
 * Creates the data of the demo at startup, with the services of easyforms (as a project does) : the forms of the grant applications and of the registrations.
 * As a project, it registers the messages of the constraints and formatters of vertigo-basics, used by the smart types of easyforms.
 */
public final class EasyFormsDemoDataInitializer implements ComponentInitializer {
	@Inject
	private EasyFormsDesignerServices easyFormsDesignerServices;
	@Inject
	private LocaleManager localeManager;

	/** {@inheritDoc} */
	@Override
	public void init() {
		localeManager.add("io.vertigo.basics.constraint.Constraint", io.vertigo.basics.constraint.Resources.values());
		localeManager.add("io.vertigo.basics.formatter.Formatter", io.vertigo.basics.formatter.Resources.values());
		final EasyForm easyForm = new EasyForm();
		easyForm.setTemplate(EasyFormsDemoData.demandeTemplate());
		EasyFormsDemoData.setDemandeFormUid(easyFormsDesignerServices.createEasyForm(easyForm).getUID());
		final EasyForm inscription = new EasyForm();
		inscription.setTemplate(EasyFormsDemoData.inscriptionTemplate());
		EasyFormsDemoData.setInscriptionFormUid(easyFormsDesignerServices.createEasyForm(inscription).getUID());
	}
}
