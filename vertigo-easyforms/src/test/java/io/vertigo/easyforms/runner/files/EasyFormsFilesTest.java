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
package io.vertigo.easyforms.runner.files;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.inject.Inject;

import org.h2.Driver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import io.vertigo.account.AccountFeatures;
import io.vertigo.commons.CommonsFeatures;
import io.vertigo.commons.transaction.VTransactionManager;
import io.vertigo.core.lang.BasicTypeAdapter;
import io.vertigo.core.node.AutoCloseableNode;
import io.vertigo.core.node.component.di.DIInjector;
import io.vertigo.core.node.config.BootConfig;
import io.vertigo.core.node.config.NodeConfig;
import io.vertigo.core.param.Param;
import io.vertigo.core.plugins.resource.classpath.ClassPathResourceResolverPlugin;
import io.vertigo.database.DatabaseFeatures;
import io.vertigo.database.impl.sql.vendor.h2.H2DataBase;
import io.vertigo.datamodel.DataModelFeatures;
import io.vertigo.datamodel.smarttype.SmartTypeManager;
import io.vertigo.datastore.DataStoreFeatures;
import io.vertigo.datastore.filestore.FileStoreManager;
import io.vertigo.datastore.filestore.model.FileInfo;
import io.vertigo.datastore.filestore.model.FileInfoURI;
import io.vertigo.datastore.impl.filestore.model.FSFile;
import io.vertigo.demo.easyforms.EasyFormsDemoUserSession;
import io.vertigo.demo.easyforms.fileinfo.DemoFileInfoStd;
import io.vertigo.demo.easyforms.fileinfo.DemoFileInfoTmp;
import io.vertigo.easyforms.EasyFormsFeatures;
import io.vertigo.easyforms.domain.EasyForm;
import io.vertigo.easyforms.runner.model.template.EasyFormsData;
import io.vertigo.easyforms.runner.model.template.item.EasyFormsTemplateItemField;
import io.vertigo.easyforms.runner.pack.provider.FieldTypeDefinitionProvider.FieldTypeEnum;
import io.vertigo.easyforms.runner.services.EasyFormsRunnerServices;
import io.vertigo.ui.core.ProtectedValueUtil;
import io.vertigo.vega.engines.webservice.json.GoogleJsonEngine;
import io.vertigo.vega.webservice.validation.UiContextResolver;
import io.vertigo.vega.webservice.validation.VegaUiMessageStack;

/**
 * Files of a form answer : upload, save, save again, removal, and the stored answer read back.
 * Replays the server side of a save : the answer posted by the page (json), the format of its fields, then persistFiles.
 */
public final class EasyFormsFilesTest {

	private static final String SECTION = "section";
	private static final String FIELD = "file";

	@Inject
	private VTransactionManager transactionManager;
	@Inject
	private FileStoreManager fileStoreManager;
	@Inject
	private SmartTypeManager smartTypeManager;
	@Inject
	private EasyFormsRunnerServices easyFormsRunnerServices;

	@TempDir
	private Path tempDir;

	private AutoCloseableNode node;

	@BeforeEach
	public void setUp() {
		node = new AutoCloseableNode(buildNodeConfig(tempDir));
		DIInjector.injectMembers(this, node.getComponentSpace());
	}

	@AfterEach
	public void tearDown() {
		if (node != null) {
			node.close();
		}
	}

	@Test
	public void testUploadedFileIsSaved() throws Exception {
		final FileInfoURI uploaded = createFile(new DemoFileInfoTmp(newVFile("uploaded.txt")));
		final EasyFormsData answer = save(Optional.empty(), postedWithFiles(ProtectedValueUtil.generateProtectedValue(uploaded)));
		final List<FileInfoURI> files = filesOf(answer);
		assertEquals(1, files.size());
		assertEquals("main", files.get(0).getDefinition().getStoreName());
		assertTrue(exists(files.get(0)));
	}

	@Test
	public void testSavedFileIsKeptWhenSavedAgain() throws Exception {
		final FileInfoURI uploaded = createFile(new DemoFileInfoTmp(newVFile("kept.txt")));
		final EasyFormsData firstSave = save(Optional.empty(), postedWithFiles(ProtectedValueUtil.generateProtectedValue(uploaded)));
		final FileInfoURI saved = filesOf(firstSave).get(0);
		// the page receives the saved answer, then posts it back unchanged
		final String page = toPage(firstSave);
		final EasyFormsData secondSave = save(Optional.of(firstSave), page);
		assertEquals(List.of(saved), filesOf(secondSave), "page : " + page);
		assertTrue(exists(saved));
	}

	@Test
	public void testUploadedFileIsKeptByTheNextSave() throws Exception {
		// as an autosave : the page keeps the reference given by the upload and posts it again
		final String uploadedReference = ProtectedValueUtil.generateProtectedValue(createFile(new DemoFileInfoTmp(newVFile("autosaved.txt"))));
		final EasyFormsData firstSave = save(Optional.empty(), postedWithFiles(uploadedReference));
		final FileInfoURI saved = filesOf(firstSave).get(0);
		final EasyFormsData secondSave = save(Optional.of(firstSave), postedWithFiles(uploadedReference));
		assertEquals(List.of(saved), filesOf(secondSave));
		assertTrue(exists(saved));
	}

	@Test
	public void testRemovedFileIsDeleted() throws Exception {
		final FileInfoURI uploaded = createFile(new DemoFileInfoTmp(newVFile("removed.txt")));
		final EasyFormsData firstSave = save(Optional.empty(), postedWithFiles(ProtectedValueUtil.generateProtectedValue(uploaded)));
		final FileInfoURI saved = filesOf(firstSave).get(0);
		final EasyFormsData secondSave = save(Optional.of(firstSave), postedWithFiles());
		assertTrue(filesOf(secondSave).isEmpty());
		assertFalse(exists(saved));
	}

	@Test
	public void testStoredAnswerIsRead() throws Exception {
		final FileInfoURI stored = createFile(new DemoFileInfoStd(newVFile("stored.txt")));
		final BasicTypeAdapter<EasyFormsData, String> storage = smartTypeManager.getTypeAdapters("sql").get(EasyFormsData.class);
		for (final String storedFile : List.of(
				"{\"_type\":\"FILE\",\"urn\":\"" + stored.toURN() + "\"}",
				"{\"type\":\"FILE\",\"urn\":\"" + stored.toURN() + "\"}")) {
			final EasyFormsData read = storage.toJava("{\"" + SECTION + "\":{\"" + FIELD + "\":[" + storedFile + "]}}", EasyFormsData.class);
			assertEquals(List.of(stored), filesOf(read), storedFile);
		}
	}

	@Test
	public void testStoredFileWithoutUrnIsReadAsNoFile() {
		final BasicTypeAdapter<EasyFormsData, String> storage = smartTypeManager.getTypeAdapters("sql").get(EasyFormsData.class);
		for (final String storedFile : List.of(
				"{\"_type\":\"FILE\",\"urn\":null}",
				"{\"type\":\"FILE\",\"urn\":null}")) {
			final EasyFormsData read = storage.toJava("{\"" + SECTION + "\":{\"" + FIELD + "\":[" + storedFile + "]}}", EasyFormsData.class);
			assertTrue(filesOf(read).isEmpty(), storedFile);
		}
	}

	/** The answer written for the page (field displayed again) holds protected references, and is read back with the same files. */
	@Test
	public void testAnswerWrittenForThePageIsReadBack() throws Exception {
		final FileInfoURI stored = createFile(new DemoFileInfoStd(newVFile("written.txt")));
		final var section = new EasyFormsData();
		section.put(FIELD, new ArrayList<>(List.of(stored)));
		final var answer = new EasyFormsData();
		answer.put(SECTION, section);
		final BasicTypeAdapter<EasyFormsData, String> ui = smartTypeManager.getTypeAdapters("ui").get(EasyFormsData.class);
		final String forThePage = ui.toBasic(answer);
		assertFalse(forThePage.contains(stored.toURN()), "the page receives the real reference of the file : " + forThePage);
		assertEquals(List.of(stored), filesOf(ui.toJava(forThePage, EasyFormsData.class)));
	}

	/** The answer as the page posts it, its file field holding the given file references. */
	private static String postedWithFiles(final String... fileReferences) {
		final StringBuilder files = new StringBuilder();
		for (final String fileReference : fileReferences) {
			files.append(files.isEmpty() ? "" : ",").append('"').append(fileReference).append('"');
		}
		return "{\"" + SECTION + "\":{\"" + FIELD + "\":[" + files + "]}}";
	}

	/** The answer as the page receives it : the view context is sent to the page by the json engine. */
	private String toPage(final EasyFormsData answer) {
		final var jsonEngine = new GoogleJsonEngine(Optional.empty(), Optional.empty(), smartTypeManager);
		jsonEngine.start();
		return jsonEngine.toJson(answer);
	}

	/** Server side of a save : the answer read from the page, the format of the file field, then persistFiles. */
	private EasyFormsData save(final Optional<EasyFormsData> previous, final String posted) {
		final BasicTypeAdapter<EasyFormsData, String> ui = smartTypeManager.getTypeAdapters("ui").get(EasyFormsData.class);
		final EasyFormsData postedAnswer = ui.toJava(posted, EasyFormsData.class);
		final var postedSection = (Map<String, Object>) postedAnswer.get(SECTION);
		final var field = new EasyFormsTemplateItemField(FIELD, FieldTypeEnum.FILE);
		final var formOwner = new EasyForm();
		final var uiContextResolver = new UiContextResolver();
		uiContextResolver.register("form", formOwner);
		final var messages = new VegaUiMessageStack(uiContextResolver);
		final Object value = easyFormsRunnerServices.formatAndCheckSingleField(formOwner, FIELD, field, postedSection.get(FIELD),
				new EasyFormsData(postedSection), Map.of(), messages);
		assertFalse(messages.hasErrors(), "the file field is in error");
		final var section = new EasyFormsData();
		section.put(FIELD, value);
		final var answer = new EasyFormsData();
		answer.put(SECTION, section);
		try (var transaction = transactionManager.createCurrentTransaction()) {
			easyFormsRunnerServices.persistFiles(previous, answer);
			transaction.commit();
		}
		return answer;
	}

	private static List<FileInfoURI> filesOf(final EasyFormsData answer) {
		final List<FileInfoURI> files = new ArrayList<>();
		for (final var section : answer.values()) {
			for (final var value : ((Map<String, Object>) section).values()) {
				if (value instanceof final FileInfoURI fileInfoURI) {
					files.add(fileInfoURI);
				} else if (value instanceof final List<?> list) {
					list.stream().filter(FileInfoURI.class::isInstance).map(FileInfoURI.class::cast).forEach(files::add);
				}
			}
		}
		return files;
	}

	private FileInfoURI createFile(final FileInfo fileInfo) {
		try (var transaction = transactionManager.createCurrentTransaction()) {
			final FileInfoURI uri = fileStoreManager.create(fileInfo).getURI();
			transaction.commit();
			return uri;
		}
	}

	/** @return if the file is in its store (FileStoreManager.read throws a NullPointerException for a missing file) */
	private boolean exists(final FileInfoURI fileInfoURI) throws IOException {
		try (var transaction = transactionManager.createCurrentTransaction()) {
			fileStoreManager.read(fileInfoURI).getVFile().createInputStream().close();
			return true;
		} catch (final NullPointerException e) {
			return false;
		}
	}

	private FSFile newVFile(final String name) throws Exception {
		final Path path = Files.createTempFile(tempDir, "easyforms-test", ".txt");
		Files.writeString(path, "content of " + name, StandardCharsets.UTF_8);
		return new FSFile(name, "text/plain", path);
	}

	private static NodeConfig buildNodeConfig(final Path tempDir) {
		return NodeConfig.builder()
				.withBoot(BootConfig.builder()
						.withLocales("fr_FR")
						.addPlugin(ClassPathResourceResolverPlugin.class)
						.build())
				.addModule(new CommonsFeatures().build())
				.addModule(new DatabaseFeatures()
						.withSqlDataBase()
						.withC3p0(
								Param.of("dataBaseClass", H2DataBase.class.getCanonicalName()),
								Param.of("jdbcDriver", Driver.class.getCanonicalName()),
								Param.of("jdbcUrl", "jdbc:h2:mem:easyformsFiles"))
						.build())
				.addModule(new DataModelFeatures().build())
				.addModule(new DataStoreFeatures()
						.withCache()
						.withMemoryCache()
						.withEntityStore()
						.withSqlEntityStore()
						.withKVStore()
						.withDelayedMemoryKV(
								Param.of("collections", "protected-value"),
								Param.of("timeToLiveSeconds", "3600"))
						.withFileStore()
						.withFsFullFileStore(
								Param.of("name", "temp"),
								Param.of("path", tempDir.resolve("tmp").toString() + "/"),
								Param.of("purgeDelayMinutes", "30"),
								Param.of("fileInfoClass", DemoFileInfoTmp.class.getName()))
						.withFsFullFileStore(
								Param.of("name", "main"),
								Param.of("path", tempDir.resolve("main").toString() + "/"),
								Param.of("purgeDelayMinutes", "0"),
								Param.of("fileInfoClass", DemoFileInfoStd.class.getName()))
						.build())
				.addModule(new AccountFeatures()
						.withSecurity(Param.of("userSessionClassName", EasyFormsDemoUserSession.class.getName()))
						.build())
				.addModule(new EasyFormsFeatures()
						.withConfig(
								Param.of("languages", "fr"),
								Param.of("filestore.tmp", "temp"),
								Param.of("filestore.persist", "main"))
						.build())
				.build();
	}
}
