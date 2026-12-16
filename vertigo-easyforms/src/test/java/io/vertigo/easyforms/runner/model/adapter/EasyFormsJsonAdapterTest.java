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
package io.vertigo.easyforms.runner.model.adapter;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import io.vertigo.easyforms.runner.model.template.EasyFormsTemplate;

public class EasyFormsJsonAdapterTest {

	@Test
	public void testTemplateWithoutSectionIsReadBack() {
		final EasyFormsJsonAdapter<EasyFormsTemplate> adapter = new EasyFormsJsonAdapter<>();
		final EasyFormsTemplate read = adapter.toJava(adapter.toBasic(new EasyFormsTemplate(List.of())), EasyFormsTemplate.class);
		Assertions.assertEquals(List.of(), read.getSections());
	}
}
