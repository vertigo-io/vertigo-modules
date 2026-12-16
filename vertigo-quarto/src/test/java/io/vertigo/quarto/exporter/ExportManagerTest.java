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
package io.vertigo.quarto.exporter;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import javax.inject.Inject;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.github.miachm.sods.Sheet;
import com.github.miachm.sods.SpreadSheet;

import io.vertigo.commons.CommonsFeatures;
import io.vertigo.core.locale.LocaleMessageText;
import io.vertigo.core.node.AutoCloseableNode;
import io.vertigo.core.node.component.di.DIInjector;
import io.vertigo.core.node.config.BootConfig;
import io.vertigo.core.node.config.DefinitionProviderConfig;
import io.vertigo.core.node.config.ModuleConfig;
import io.vertigo.core.node.config.NodeConfig;
import io.vertigo.core.plugins.resource.classpath.ClassPathResourceResolverPlugin;
import io.vertigo.datamodel.DataModelFeatures;
import io.vertigo.datamodel.data.model.DtList;
import io.vertigo.datamodel.impl.smarttype.ModelDefinitionProvider;
import io.vertigo.datastore.DataStoreFeatures;
import io.vertigo.quarto.QuartoFeatures;
import io.vertigo.quarto.exporter.data.DtDefinitions.ContinentFields;
import io.vertigo.quarto.exporter.data.DtDefinitions.CountryFields;
import io.vertigo.quarto.exporter.data.TestExporterSmartTypes;
import io.vertigo.quarto.exporter.data.domain.Continent;
import io.vertigo.quarto.exporter.data.domain.Country;
import io.vertigo.quarto.exporter.model.ExportBuilder;
import io.vertigo.quarto.exporter.model.ExportFormat;

/**
 * Test de l'implémentation standard.
 *
 * @author dchallas
 */
public final class ExportManagerTest {
	// Répertoire de test
	private static String OUTPUT_PATH = "c:/tmp/";

	@Inject
	private ExporterManager exportManager;

	private AutoCloseableNode node;

	@BeforeEach
	public void setUp() {
		node = new AutoCloseableNode(buildNodeConfig());
		DIInjector.injectMembers(this, node.getComponentSpace());
	}

	@AfterEach
	public void tearDown() {
		if (node != null) {
			node.close();
		}
	}

	private NodeConfig buildNodeConfig() {
		return NodeConfig.builder()
				.withBoot(BootConfig.builder()
						.withLocales("fr_FR")
						.addPlugin(ClassPathResourceResolverPlugin.class)
						.build())
				.addModule(new CommonsFeatures().build())
				.addModule(new DataModelFeatures().build())
				.addModule(new DataStoreFeatures()
						.withCache()
						.withMemoryCache()
						.withEntityStore()
						.build())
				.addModule(new QuartoFeatures()
						.withExporter()
						.withCSVExporter()
						.withPDFExporter()
						.withRTFExporter()
						.withXLSExporter()
						.withXLSXExporter()
						.withODSExporter()
						.build())
				.addModule(ModuleConfig.builder("myApp")
						.addDefinitionProvider(DefinitionProviderConfig.builder(ModelDefinitionProvider.class)
								.addDefinitionResource("smarttypes", TestExporterSmartTypes.class.getName())
								.addDefinitionResource("dtobjects", "io.vertigo.quarto.exporter.data.DtDefinitions")
								.build())
						.build())
				.build();
	}

	/**
	 * Test l'export CSV.
	 */
	@Test
	public void testExportHandlerCSV() {
		final var dtc = buildCountries();

		final var export = new ExportBuilder(ExportFormat.CSV, OUTPUT_PATH + "test.csv")
				.beginSheet(dtc, "famille")
				.endSheet()
				.build();
		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	private void nop(final Object o) {
		// nop
	}

	/**
	 * Test l'export CSV d'un objet.
	 */
	@Test
	public void testExportObject() {
		final var china = new Country().setName("china");

		final var export = new ExportBuilder(ExportFormat.CSV, OUTPUT_PATH + "test2.csv")
				.beginSheet(china, "china")
				.endSheet()
				.build();
		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export CSV d'un champs donnée.
	 */
	@Test
	public void testExportField() {
		final var china = new Country().setName("china");

		final var export = new ExportBuilder(ExportFormat.CSV, OUTPUT_PATH + "test3.csv")
				.beginSheet(china, "china")
				.addField(CountryFields.name)
				.endSheet()
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export CSV d'un champs avec label surchargé.
	 */
	@Test
	public void testExportFieldOverrideLabel() {
		final var china = new Country().setName("china");

		final var export = new ExportBuilder(ExportFormat.CSV, OUTPUT_PATH + "test3.csv")
				.beginSheet(china, "china")
				.addField(CountryFields.name, LocaleMessageText.of("test"))
				.endSheet()
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export CSV d'un champs avec une dénormalisation de sa valeur.
	 */
	@Test
	public void testExportFieldDenorm() {
		final var dtc = buildContinents();
		final var germany = new Country()
				.setId(1L)
				.setConId(10L)
				.setName("germany");

		final var export = new ExportBuilder(ExportFormat.CSV, OUTPUT_PATH + "test4.csv")
				.beginSheet(germany, "germany")
				.addField(CountryFields.conId, dtc, ContinentFields.name)
				.endSheet()
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export CSV d'un champs avec une dénormalisation de sa valeur, et
	 * surcharge du label.
	 */
	@Test
	public void testExportFieldDenormOverrideLabel() {
		final var dtc = buildCountries();
		final var germany = new Country()
				.setId(1L)
				.setName("germany");

		final var export = new ExportBuilder(ExportFormat.CSV, OUTPUT_PATH + "test5.csv")
				.beginSheet(germany, "country")
				.addField(CountryFields.id, dtc, CountryFields.name, LocaleMessageText.of("test"))
				.endSheet()
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export Excel.
	 */
	@Test
	public void testExportHandlerXLS() {
		final var countries = buildCountries();
		final var contients = buildContinents();

		final var export = new ExportBuilder(ExportFormat.XLS, OUTPUT_PATH + "test.xls")
				.beginSheet(countries, "countries")
				.addField(CountryFields.conId, contients, ContinentFields.name)
				.addField(CountryFields.continent)
				.addField(CountryFields.active)
				.addField(CountryFields.localDate)
				.addField(CountryFields.instant)
				.endSheet()
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export Excel.
	 */
	@Test
	public void testExportHandlerXLSX() {
		final var countries = buildCountries();
		final var contients = buildContinents();

		final var export = new ExportBuilder(ExportFormat.XLSX, OUTPUT_PATH + "test.xlsx")
				.beginSheet(countries, "countries")
				.addField(CountryFields.conId, contients, ContinentFields.name)
				.addField(CountryFields.continent)
				.addField(CountryFields.active)
				.addField(CountryFields.localDate)
				.addField(CountryFields.instant)
				.endSheet()
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export RTF.
	 */
	@Test
	public void testExportHandlerRTF() {
		final var dtc = buildCountries();

		final var export = new ExportBuilder(ExportFormat.RTF, OUTPUT_PATH + "test.rtf")
				.withAuthor("test")
				.withTitle("test title")
				.beginSheet(dtc, "famille")
				.endSheet()
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export PDF.
	 */
	@Test
	public void testExportHandlerPDF() {
		final var dtc = buildCountries();

		final var export = new ExportBuilder(ExportFormat.PDF, OUTPUT_PATH + "test.pdf")
				.beginSheet(dtc, "famille")
				.endSheet()
				.withAuthor("test")
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test l'export ODS.
	 */
	@Test
	public void testExportHandlerODS() {
		final var dtc = buildCountries();

		final var export = new ExportBuilder(ExportFormat.ODS, OUTPUT_PATH + "test.ods")
				.beginSheet(dtc, "famille")
				.endSheet()
				.withAuthor("test")
				.build();

		final var result = exportManager.createExportFile(export);
		nop(result);
	}

	/**
	 * Test the dates of an ODS export : a LocalDate is a date cell, an Instant is a date-time cell in UTC.
	 */
	@Test
	public void testExportHandlerODSDates() throws IOException {
		final var france = new Country()
				.setId(1L)
				.setName("France")
				.setLocalDate(LocalDate.of(2018, 10, 15))
				.setInstant(Instant.parse("2026-12-15T10:30:00Z"));
		final var japan = new Country()
				.setId(4L)
				.setName("japan")
				.setLocalDate(LocalDate.of(2015, 7, 2))
				.setInstant(Instant.parse("2026-01-05T08:05:45.123Z"));
		final var dtc = new DtList<>(Country.class);
		dtc.add(france);
		dtc.add(japan);

		final var export = new ExportBuilder(ExportFormat.ODS, OUTPUT_PATH + "testDates.ods")
				.beginSheet(dtc, "countries")
				.addField(CountryFields.localDate)
				.addField(CountryFields.instant)
				.endSheet()
				.build();
		final var result = exportManager.createExportFile(export);

		try (final InputStream inputStream = result.createInputStream()) {
			final Sheet sheet = new SpreadSheet(inputStream).getSheet(0);
			Assertions.assertEquals(LocalDate.of(2018, 10, 15), sheet.getRange(1, 0).getValue());
			Assertions.assertEquals(LocalDateTime.of(2026, 12, 15, 10, 30, 0), sheet.getRange(1, 1).getValue());
			Assertions.assertEquals(LocalDate.of(2015, 7, 2), sheet.getRange(2, 0).getValue());
			Assertions.assertEquals(LocalDateTime.of(2026, 1, 5, 8, 5, 45, 123_000_000), sheet.getRange(2, 1).getValue());
		}
	}

	/**
	 * Test the content of an XLS export : the header row, a text, a number, a boolean, a date and a date-time.
	 */
	@Test
	public void testExportHandlerXLSContent() throws IOException {
		assertExcelContent(ExportFormat.XLS, "testContent.xls");
	}

	/**
	 * Test the content of an XLSX export : the header row, a text, a number, a boolean, a date and a date-time.
	 */
	@Test
	public void testExportHandlerXLSXContent() throws IOException {
		assertExcelContent(ExportFormat.XLSX, "testContent.xlsx");
	}

	private void assertExcelContent(final ExportFormat exportFormat, final String fileName) throws IOException {
		final var france = new Country()
				.setId(1L)
				.setName("France")
				.setActive(true)
				.setLocalDate(LocalDate.of(2018, 10, 15))
				.setInstant(Instant.parse("2026-12-15T10:30:00Z"));
		final var japan = new Country()
				.setId(4L)
				.setName("japan")
				.setActive(false)
				.setLocalDate(LocalDate.of(2015, 7, 2))
				.setInstant(Instant.parse("2026-01-05T08:05:00Z"));
		final var dtc = new DtList<>(Country.class);
		dtc.add(france);
		dtc.add(japan);

		final var export = new ExportBuilder(exportFormat, OUTPUT_PATH + fileName)
				.beginSheet(dtc, "countries")
				.addField(CountryFields.name)
				.addField(CountryFields.id)
				.addField(CountryFields.active)
				.addField(CountryFields.localDate)
				.addField(CountryFields.instant)
				.endSheet()
				.build();
		final var result = exportManager.createExportFile(export);

		try (final InputStream inputStream = result.createInputStream();
				final Workbook workbook = WorkbookFactory.create(inputStream)) {
			Assertions.assertEquals(1, workbook.getNumberOfSheets());
			Assertions.assertEquals("countries", workbook.getSheetName(0));
			//header row : the labels of the fields, bold on a grey background
			final Row headerRow = workbook.getSheetAt(0).getRow(0);
			Assertions.assertEquals(5, headerRow.getLastCellNum());
			Assertions.assertEquals("name", headerRow.getCell(0).getStringCellValue());
			Assertions.assertEquals("id of the country", headerRow.getCell(1).getStringCellValue());
			Assertions.assertEquals("instant", headerRow.getCell(4).getStringCellValue());
			Assertions.assertTrue(workbook.getFontAt(headerRow.getCell(0).getCellStyle().getFontIndex()).getBold());
			Assertions.assertEquals(IndexedColors.GREY_40_PERCENT.getIndex(), headerRow.getCell(0).getCellStyle().getFillForegroundColor());
			//first row
			final Row franceRow = workbook.getSheetAt(0).getRow(1);
			Assertions.assertEquals(CellType.STRING, franceRow.getCell(0).getCellType());
			Assertions.assertEquals("France", franceRow.getCell(0).getStringCellValue());
			final Cell idCell = franceRow.getCell(1);
			Assertions.assertEquals(CellType.NUMERIC, idCell.getCellType());
			Assertions.assertEquals(1.0, idCell.getNumericCellValue());
			Assertions.assertEquals("#,##0", idCell.getCellStyle().getDataFormatString());
			Assertions.assertEquals("Oui", franceRow.getCell(2).getStringCellValue());
			final Cell localDateCell = franceRow.getCell(3);
			Assertions.assertEquals(CellType.NUMERIC, localDateCell.getCellType());
			Assertions.assertTrue(DateUtil.isCellDateFormatted(localDateCell));
			Assertions.assertEquals("m/d/yy", localDateCell.getCellStyle().getDataFormatString());
			Assertions.assertEquals(LocalDateTime.of(2018, 10, 15, 0, 0), localDateCell.getLocalDateTimeCellValue());
			final Cell instantCell = franceRow.getCell(4);
			Assertions.assertEquals(CellType.NUMERIC, instantCell.getCellType());
			Assertions.assertTrue(DateUtil.isCellDateFormatted(instantCell));
			Assertions.assertEquals("m/d/yy h:mm", instantCell.getCellStyle().getDataFormatString());
			Assertions.assertEquals(LocalDateTime.of(2026, 12, 15, 10, 30), instantCell.getLocalDateTimeCellValue());
			//second row
			final Row japanRow = workbook.getSheetAt(0).getRow(2);
			Assertions.assertEquals("japan", japanRow.getCell(0).getStringCellValue());
			Assertions.assertEquals(4.0, japanRow.getCell(1).getNumericCellValue());
			Assertions.assertEquals("Non", japanRow.getCell(2).getStringCellValue());
			Assertions.assertEquals(LocalDateTime.of(2015, 7, 2, 0, 0), japanRow.getCell(3).getLocalDateTimeCellValue());
			Assertions.assertEquals(LocalDateTime.of(2026, 1, 5, 8, 5), japanRow.getCell(4).getLocalDateTimeCellValue());
			Assertions.assertEquals("m/d/yy h:mm", japanRow.getCell(4).getCellStyle().getDataFormatString());
			Assertions.assertNull(workbook.getSheetAt(0).getRow(3));
		}
	}

	private static DtList<Continent> buildContinents() {
		final var europe = new Continent().setId(10L).setName("Europe");
		final var america = new Continent().setId(20L).setName("America");
		final var unknownContinent = new Continent().setId(30L); //no name
		final var asie = new Continent().setId(40L).setName("Asie");

		final var dtc = new DtList<>(Continent.class);
		// les index sont données par ordre alpha > null à la fin >
		dtc.add(america);
		dtc.add(asie);
		dtc.add(europe);
		dtc.add(unknownContinent);
		return dtc;
	}

	private static DtList<Country> buildCountries() {
		final var france = new Country()
				.setId(1L)
				.setConId(10L)
				.setName("France")
				.setContinent(new Continent().setId(10L).setName("Europe"))
				.setActive(true)
				.setLocalDate(LocalDate.of(2018, 10, 15))
				.setInstant(Instant.now());
		final var usa = new Country()
				.setId(2L)
				.setConId(20L)
				.setName("usa")
				.setContinent(new Continent().setId(20L).setName("America"))
				.setActive(true)
				.setLocalDate(LocalDate.of(2017, 9, 14))
				.setInstant(Instant.now().minus(2, ChronoUnit.MINUTES));
		final var unknownCountry = new Country()
				.setId(3L)
				.setConId(30L)
				.setContinent(new Continent().setId(30L)) //no name
				.setActive(false)
				.setLocalDate(LocalDate.of(2016, 8, 13))
				.setInstant(Instant.now().minus(4, ChronoUnit.MINUTES)); //no name
		final var japan = new Country()
				.setId(4L)
				.setConId(40L)
				.setName("japan")
				.setContinent(new Continent().setId(40L).setName("Asie"))
				.setActive(true)
				.setLocalDate(LocalDate.of(2015, 7, 12))
				.setInstant(Instant.now().minus(6, ChronoUnit.MINUTES));

		final var dtc = new DtList<>(Country.class);
		// les index sont données par ordre alpha > null à la fin >
		dtc.add(france);
		dtc.add(usa);
		dtc.add(unknownCountry);
		dtc.add(japan);
		return dtc;
	}
}
