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
package io.vertigo.demo.easyforms.services;

import java.util.Optional;

import javax.inject.Inject;

import io.vertigo.commons.transaction.Transactional;
import io.vertigo.core.node.component.Component;
import io.vertigo.datamodel.data.model.UID;
import io.vertigo.datastore.entitystore.EntityStoreManager;
import io.vertigo.demo.easyforms.domain.Demande;
import io.vertigo.easyforms.runner.model.template.EasyFormsData;
import io.vertigo.easyforms.runner.services.EasyFormsRunnerServices;

/**
 * The grant applications of the demo, saved as a project does : the files of the answer are persisted (temporary files moved
 * to the persistent store, removed files deleted), then the application is stored.
 */
@Transactional
public class DemandeServices implements Component {

	@Inject
	private EntityStoreManager entityStoreManager;
	@Inject
	private EasyFormsRunnerServices easyFormsRunnerServices;

	/**
	 * @param demId id of the application
	 * @return the stored application
	 */
	public Demande getDemande(final Long demId) {
		return entityStoreManager.readOne(UID.of(Demande.class, demId));
	}

	/**
	 * Saves an application : creates it or updates it.
	 * @param demande the application, its answer already checked by the runner
	 * @return the saved application
	 */
	public Demande save(final Demande demande) {
		final Optional<EasyFormsData> previousAnswer = demande.getDemId() == null
				? Optional.empty()
				: Optional.ofNullable(getDemande(demande.getDemId()).getFormulaire());
		easyFormsRunnerServices.persistFiles(previousAnswer, demande.getFormulaire());
		if (demande.getDemId() == null) {
			return entityStoreManager.create(demande);
		}
		entityStoreManager.update(demande);
		return demande;
	}
}
