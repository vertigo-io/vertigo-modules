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
package io.vertigo.demo.easyforms.domain;

import io.vertigo.datamodel.data.model.Entity;
import io.vertigo.datamodel.data.model.UID;
import io.vertigo.datamodel.data.stereotype.Field;
import io.vertigo.datamodel.data.util.DataModelUtil;
import io.vertigo.easyforms.runner.model.template.EasyFormsData;

/**
 * A grant application of an association : its answer to the form of the demo (as a project entity holding an easy form).
 */
public final class Demande implements Entity {
	private static final long serialVersionUID = 1L;

	private Long demId;
	private String titre;
	private EasyFormsData formulaire;

	@Override
	public UID<Demande> getUID() {
		return UID.of(this);
	}

	@Field(smartType = "STyEfId", type = "ID", cardinality = io.vertigo.core.lang.Cardinality.ONE, label = "Id")
	public Long getDemId() {
		return demId;
	}

	public void setDemId(final Long demId) {
		this.demId = demId;
	}

	@Field(smartType = "STyEfLabel", label = "Titre")
	public String getTitre() {
		return titre;
	}

	public void setTitre(final String titre) {
		this.titre = titre;
	}

	@Field(smartType = "STyEfFormData", label = "Formulaire")
	public EasyFormsData getFormulaire() {
		return formulaire;
	}

	public void setFormulaire(final EasyFormsData formulaire) {
		this.formulaire = formulaire;
	}

	/** {@inheritDoc} */
	@Override
	public String toString() {
		return DataModelUtil.toString(this);
	}
}
