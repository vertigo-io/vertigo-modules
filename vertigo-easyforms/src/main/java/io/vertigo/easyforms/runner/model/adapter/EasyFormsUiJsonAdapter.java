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

import io.vertigo.ui.core.FileInfoURIAdapter;

/**
 * Adapter of the form data exchanged with the browser : as the stored form data, but a file is written and read
 * by its protected reference (FileInfoURIAdapter of vertigo-ui).
 *
 * @param <C> type of the form data
 */
public final class EasyFormsUiJsonAdapter<C> extends EasyFormsJsonAdapter<C> {

	public EasyFormsUiJsonAdapter() {
		super(new FileInfoURIAdapter());
	}
}
