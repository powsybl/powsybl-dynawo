/**
 * Copyright (c) 2024, RTE (http://www.rte-france.com/)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.dynawo.suppliers;

import com.google.auto.service.AutoService;
import com.powsybl.commons.PowsyblException;
import com.powsybl.commons.report.PowsyblCoreReportResourceBundle;
import com.powsybl.commons.report.ReportNode;
import com.powsybl.commons.test.PowsyblTestReportResourceBundle;
import com.powsybl.commons.test.TestUtil;
import com.powsybl.dynamicsimulation.DynamicModel;
import com.powsybl.dynawo.builders.ModelConfigsHandler;
import com.powsybl.dynawo.commons.PowsyblDynawoReportResourceBundle;
import com.powsybl.dynawo.models.TransformerSide;
import com.powsybl.dynawo.models.automationsystems.TapChangerAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.TapChangerBlockingAutomationSystemBuilder;
import com.powsybl.dynawo.models.generators.SynchronizedGeneratorBuilder;
import com.powsybl.dynawo.models.generators.SynchronousGeneratorBuilder;
import com.powsybl.dynawo.suppliers.dynamicmodels.*;
import com.powsybl.iidm.network.*;
import com.powsybl.iidm.network.test.EurostagTutorialExample1Factory;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.StringWriter;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Function;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
class DynawoModelsSupplierTest {

    @Test
    void testDynamicModelSupplier() {
        Network network = EurostagTutorialExample1Factory.createWithLFResults();
        List<DynamicModelConfig> modelConfigList = getModelConfigs();
        List<DynamicModel> models = new DynawoModelsSupplier(modelConfigList).get(network, ReportNode.NO_OP);

        DynamicModel gen = SynchronizedGeneratorBuilder.of(network, "GeneratorPQ")
                .staticId("GEN")
                .parameterSetId("DM_GEN")
                .build();
        DynamicModel tc = TapChangerAutomationSystemBuilder.of(network, "TapChangerAutomationSystem")
                .dynamicModelId("TC")
                .parameterSetId("tc_par")
                .staticId("LOAD")
                .side(TransformerSide.LOW_VOLTAGE)
                .build();
        DynamicModel tcb = TapChangerBlockingAutomationSystemBuilder.of(network, "TapChangerBlockingAutomationSystem")
                .dynamicModelId("TCB1")
                .parameterSetId("tcb_par")
                .transformers("NGEN_NHV1", "NHV2_NLOAD")
                .uMeasurements(new Collection[]{List.of("OldNGen", "NGEN"), List.of("NHV1", "NHV2")})
                .build();
        DynamicModel tcb2 = TapChangerBlockingAutomationSystemBuilder.of(network, "TapChangerBlockingAutomationSystem")
                .dynamicModelId("TCB2")
                .parameterSetId("tcb_par")
                .transformers("NGEN_NHV2")
                .uMeasurements("NHV2")
                .build();

        assertEquals(4, models.size());
        assertThat(models.get(0)).usingRecursiveComparison().isEqualTo(gen);
        assertThat(models.get(1)).usingRecursiveComparison().isEqualTo(tc);
        assertThat(models.get(2)).usingRecursiveComparison().isEqualTo(tcb);
        assertThat(models.get(3)).usingRecursiveComparison().isEqualTo(tcb2);
    }

    @Test
    void testWrongNameBuilder() {
        Network network = EurostagTutorialExample1Factory.create();
        List<DynamicModelConfig> modelConfigList = List.of(
                new DynamicModelConfig("WrongName", "param", Collections.emptyList())
        );
        List<DynamicModel> models = new DynawoModelsSupplier(modelConfigList).get(network, ReportNode.NO_OP);
        assertTrue(models.isEmpty());
    }

    @Test
    void testSupplierFromPath() throws URISyntaxException {
        Network network = EurostagTutorialExample1Factory.createWithLFResults();
        Path path = Path.of(Objects.requireNonNull(getClass().getResource("/suppliers/dynamicModels.json")).toURI());
        List<DynamicModel> models = DynawoModelsSupplier.load(path).get(network);
        assertEquals(4, models.size());
    }

    @Test
    void testModelConfigDeserializer() throws IOException {
        DynawoSupplierJsonDeserializer deserializer = new DynawoSupplierJsonDeserializer();
        try (InputStream is = getClass().getResourceAsStream("/suppliers/dynamicModels.json")) {
            DynamicModelConfigs configs = deserializer.deserialize(is);
            assertThat(configs.dynamicModelConfigList()).hasSize(3).satisfiesExactly(
                    l -> assertThat(l).usingRecursiveComparison().isEqualTo(getLoadConfig()),
                    tcb -> assertThat(tcb).usingRecursiveComparison().isEqualTo(getTcbConfig()),
                    gen -> assertThat(gen).usingRecursiveComparison().isEqualTo(getGenConfig()));
            assertThat(configs.dynamicAlternativeModelsConfiglist()).hasSize(1).satisfiesExactly(
                    gen -> assertThat(gen).usingRecursiveComparison().isEqualTo(getAlternativeModelGenConfig()));
            assertThat(configs.dynamicMultipleModelsConfigList()).isEmpty();
        }
    }

    @Test
    void testMultipleModelsDeserializer() throws IOException {
        String json = """
                {
                  "multipleModels": [
                    {
                      "resolverName": "TestGeographicalTags",
                      "identifiableType": "GENERATOR"
                    }
                  ]
                }
                """;
        DynawoSupplierJsonDeserializer deserializer = new DynawoSupplierJsonDeserializer();
        try (InputStream is = new java.io.ByteArrayInputStream(json.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            DynamicModelConfigs configs = deserializer.deserialize(is);
            assertTrue(configs.dynamicModelConfigList().isEmpty());
            assertTrue(configs.dynamicAlternativeModelsConfiglist().isEmpty());
            assertThat(configs.dynamicMultipleModelsConfigList()).hasSize(1).satisfiesExactly(
                    m -> {
                        assertEquals("TestGeographicalTags", m.modelResolverName());
                        assertEquals(IdentifiableType.GENERATOR, m.identifiableType());
                    }
            );
        }
    }

    @Test
    void wrongPropertyException() {
        Network network = EurostagTutorialExample1Factory.create();
        DynamicModelConfig modelConfig = new DynamicModelConfig("LoadAlphaBeta", "LAB", List.of(
                new PropertyBuilder()
                        .name("wrongName")
                        .value("LOAD")
                        .type(PropertyType.STRING)
                        .build()
        ));
        DynawoModelsSupplier supplier = new DynawoModelsSupplier(List.of(modelConfig));
        Exception e = assertThrows(PowsyblException.class, () -> supplier.get(network, ReportNode.NO_OP));
        assertEquals("Method wrongName not found for parameter LOAD on builder BaseLoadBuilder", e.getMessage());
    }

    @Test
    void testAlternativeModels() throws IOException {
        Network network = EurostagTutorialExample1Factory.createWithLFResults();
        ReportNode reportNode = createReportNode();
        DynamicModelConfigs configs = new DynamicModelConfigs(Collections.emptyList(), List.of(getAlternativeModelGenConfig()));
        List<DynamicModel> models = new DynawoModelsSupplier(configs).get(network, reportNode);

        DynamicModel gen = SynchronizedGeneratorBuilder.of(network, "GeneratorPV")
                .staticId("GEN")
                .parameterSetId("GPV_GEN")
                .build();
        assertThat(models).hasSize(1).satisfiesExactly(
                g -> assertThat(g).usingRecursiveComparison().isEqualTo(gen));

        String expectedReport = """
                + Supplier test
                   + Dynawo Dynamic Models Supplier
                      + Alternative models configuration resolving
                         Controllable model GeneratorPV selected
                      Model GeneratorPV GEN instantiation OK
                """;
        assertReport(expectedReport, reportNode);
    }

    @Test
    void testResolverNotFound() {
        Network network = EurostagTutorialExample1Factory.createWithLFResults();
        List<AlternativeModelConfig> genConfig = List.of(
                new AlternativeModelConfig("GeneratorPQ", "GPQ_"),
                new AlternativeModelConfig("GeneratorPV", "GPV_")
        );
        DynamicAlternativeModelsConfig altModelGen = new DynamicAlternativeModelsConfig(
                genConfig,
                "WrongResolverName",
                SetGroupType.PREFIX,
                List.of(
                        new PropertyBuilder()
                                .name("staticId")
                                .value("GEN")
                                .type(PropertyType.STRING)
                                .build()));
        DynamicModelConfigs configs = new DynamicModelConfigs(Collections.emptyList(), List.of(altModelGen));
        List<DynamicModel> models = new DynawoModelsSupplier(configs).get(network, ReportNode.NO_OP);

        assertThat(models).isEmpty();
    }

    @Test
    void testAlternativeModelNotFound() {
        Network network = EurostagTutorialExample1Factory.createWithLFResults();
        List<AlternativeModelConfig> genConfig = List.of(
                new AlternativeModelConfig("GeneratorAlphaBeta", "GF_"),
                new AlternativeModelConfig("GeneratorPVFixed", "GPVF_")
        );
        DynamicAlternativeModelsConfig altModelGen = new DynamicAlternativeModelsConfig(
                genConfig,
                "ControllableModel",
                SetGroupType.PREFIX,
                List.of(
                        new PropertyBuilder()
                                .name("staticId")
                                .value("GEN")
                                .type(PropertyType.STRING)
                                .build()));
        DynamicModelConfigs configs = new DynamicModelConfigs(Collections.emptyList(), List.of(altModelGen));
        List<DynamicModel> models = new DynawoModelsSupplier(configs).get(network, ReportNode.NO_OP);

        assertThat(models).isEmpty();
    }

    @Test
    void testMultipleModels() throws IOException {
        Network network = EurostagTutorialExample1Factory.createWithMultipleConnectedComponents();
        ReportNode reportNode = createReportNode();
        DynamicModelConfig modelConfig = new DynamicModelConfig("GeneratorPQ", "GPQ", List.of(
                new PropertyBuilder()
                        .name("staticId")
                        .value("GEN3")
                        .type(PropertyType.STRING)
                        .build()
        ));
        DynamicMultipleModelsConfig mm = new DynamicMultipleModelsConfig("TestGeographicalTags", IdentifiableType.GENERATOR);
        DynamicModelConfigs configs = new DynamicModelConfigs(List.of(modelConfig), Collections.emptyList(), List.of(mm));
        List<DynamicModel> models = new DynawoModelsSupplier(configs).get(network, reportNode);

        DynamicModel specifiedGen = SynchronizedGeneratorBuilder.of(network, "GeneratorPQ")
                .staticId("GEN3")
                .parameterSetId("GPQ")
                .build();
        DynamicModel gen1 = SynchronousGeneratorBuilder.of(network, "GeneratorSynchronousFourWindings")
                .staticId("GEN")
                .parameterSetId("GFW")
                .build();
        DynamicModel gen2 = SynchronizedGeneratorBuilder.of(network, "GeneratorPV")
                .staticId("GEN2")
                .parameterSetId("GPV")
                .build();
        assertThat(models).hasSize(3).satisfiesExactly(
                g -> assertThat(g).usingRecursiveComparison().isEqualTo(specifiedGen),
                g1 -> assertThat(g1).usingRecursiveComparison().isEqualTo(gen1),
                g2 -> assertThat(g2).usingRecursiveComparison().isEqualTo(gen2));

        String expectedReport = """
                + Supplier test
                   + Dynawo Dynamic Models Supplier
                      + Multiple models configuration resolving
                         + Test geographical tags
                            Injection GEN has geographical tag: resolved to GeneratorSynchronousFourWindings
                            Injection GEN2 has no geographical tags: resolved to GeneratorPV
                      Model GeneratorPQ GEN3 instantiation OK
                      Model GeneratorSynchronousFourWindings GEN instantiation OK
                      Model GeneratorPV GEN2 instantiation OK
                """;
        assertReport(expectedReport, reportNode);
    }

    @Test
    void testMultipleModelsFromJson() throws IOException {
        Network network = EurostagTutorialExample1Factory.create();
        try (InputStream is = getClass().getResourceAsStream("/suppliers/dynamicMultipleModels.json")) {
            List<DynamicModel> models = DynawoModelsSupplier.load(is).get(network);

            DynamicModel gen1 = SynchronousGeneratorBuilder.of(network, "GeneratorSynchronousFourWindings")
                    .staticId("GEN")
                    .parameterSetId("GFW")
                    .build();
            assertThat(models).hasSize(1).satisfiesExactlyInAnyOrder(
                    dm -> assertThat(dm).usingRecursiveComparison().isEqualTo(gen1));
        }
    }

    @Test
    void testMultipleModelsNotFound() throws IOException {
        Network network = EurostagTutorialExample1Factory.create();
        DynamicMultipleModelsConfig multipleConfig = new DynamicMultipleModelsConfig("WrongResolverName", IdentifiableType.BUS);
        DynamicModelConfigs configs = new DynamicModelConfigs(List.of(), List.of(), List.of(multipleConfig));
        DynawoModelsSupplier supplier = new DynawoModelsSupplier(configs);
        ReportNode reportNode = createReportNode();
        List<DynamicModel> models = supplier.get(network, reportNode);
        assertTrue(models.isEmpty());
        String expectedReport = """
                + Supplier test
                   + Dynawo Dynamic Models Supplier
                      + Multiple models configuration resolving
                         Model resolver WrongResolverName not found, models using this resolver will be skipped
                """;
        assertReport(expectedReport, reportNode);
    }

    private static List<DynamicModelConfig> getModelConfigs() {
        return List.of(
                new DynamicModelConfig("GeneratorPQ", "DM_", SetGroupType.PREFIX, List.of(
                        new PropertyBuilder()
                                .name("staticId")
                                .value("GEN")
                                .type(PropertyType.STRING)
                                .build())),
                new DynamicModelConfig("TapChangerAutomationSystem", "tc_par", SetGroupType.FIXED, List.of(
                        new PropertyBuilder()
                                .name("dynamicModelId")
                                .value("TC")
                                .type(PropertyType.STRING)
                                .build(),
                        new PropertyBuilder()
                                .name("staticId")
                                .value("LOAD")
                                .type(PropertyType.STRING)
                                .build(),
                        new PropertyBuilder()
                                .name("side")
                                .value("LOW_VOLTAGE")
                                .type(PropertyType.STRING)
                                .build())),
                getTcbConfig(),
                getSimpleTcbConfig()
        );
    }

    private static DynamicModelConfig getLoadConfig() {
        return new DynamicModelConfig("LoadAlphaBeta", "_DM", SetGroupType.SUFFIX, List.of(
                new PropertyBuilder()
                        .name("staticId")
                        .value("LOAD")
                        .type(PropertyType.STRING)
                        .build()));
    }

    private static DynamicModelConfig getTcbConfig() {
        return new DynamicModelConfig("TapChangerBlockingAutomationSystem", "tcb_par", SetGroupType.FIXED, List.of(
                new PropertyBuilder()
                        .name("dynamicModelId")
                        .value("TCB1")
                        .type(PropertyType.STRING)
                        .build(),
                new PropertyBuilder()
                        .name("transformers")
                        .values(List.of("NGEN_NHV1", "NHV2_NLOAD"))
                        .type(PropertyType.STRING)
                        .build(),
                new PropertyBuilder()
                        .name("uMeasurements")
                        .arrays(List.of(List.of("OldNGen", "NGEN"), List.of("NHV1", "NHV2")))
                        .type(PropertyType.STRING)
                        .build()
        ));
    }

    private static DynamicModelConfig getSimpleTcbConfig() {
        return new DynamicModelConfig("TapChangerBlockingAutomationSystem", "tcb_par", SetGroupType.FIXED, List.of(
                new PropertyBuilder()
                        .name("dynamicModelId")
                        .value("TCB2")
                        .type(PropertyType.STRING)
                        .build(),
                new PropertyBuilder()
                        .name("transformers")
                        .value("NGEN_NHV2")
                        .type(PropertyType.STRING)
                        .build(),
                new PropertyBuilder()
                        .name("uMeasurements")
                        .value("NHV2")
                        .type(PropertyType.STRING)
                        .build()
        ));
    }

    private static DynamicModelConfig getGenConfig() {
        return new DynamicModelConfig("GeneratorPVFixed", "DM_", SetGroupType.PREFIX, List.of(
                new PropertyBuilder()
                        .name("staticId")
                        .values(List.of("ALT_ID", "GEN"))
                        .type(PropertyType.STRING)
                        .build()));
    }

    private static DynamicAlternativeModelsConfig getAlternativeModelGenConfig() {
        List<AlternativeModelConfig> genConfig = List.of(
                new AlternativeModelConfig("GeneratorPQ", "GPQ_"),
                new AlternativeModelConfig("GeneratorPV", "GPV_")
        );
        return new DynamicAlternativeModelsConfig(
                genConfig,
                "ControllableModel",
                SetGroupType.PREFIX,
                List.of(new PropertyBuilder()
                        .name("staticId")
                        .value("GEN")
                        .type(PropertyType.STRING)
                        .build()));
    }

    private ReportNode createReportNode() {
        return ReportNode.newRootReportNode()
                .withStrictMode(false)
                .withLocale(Locale.US)
                .withResourceBundles(PowsyblCoreReportResourceBundle.BASE_NAME,
                        PowsyblDynawoReportResourceBundle.BASE_NAME,
                        PowsyblTestReportResourceBundle.TEST_BASE_NAME)
                .withMessageTemplate("supplierTest")
                .build();
    }

    private void assertReport(String expectedReport, ReportNode reportNode) throws IOException {
        StringWriter sw = new StringWriter();
        reportNode.print(sw);
        assertEquals(expectedReport, TestUtil.normalizeLineSeparator(sw.toString()));
    }

    @AutoService(ModelResolver.class)
    public static class ControllableModelResolver implements ModelResolver {

        @Override
        public String getName() {
            return "ControllableModel";
        }

        @Override
        public DynamicModelConfig resolveAlternativeModels(Network network, List<AlternativeModelConfig> alternativeModelConfigs,
                                                           SetGroupType groupType, List<Property> properties, ReportNode reportNode) {
            ModelConfigsHandler handler = ModelConfigsHandler.getInstance();
            AlternativeModelConfig config = alternativeModelConfigs.stream()
                    .filter(mc -> handler.getModelConfig(mc.model()).isControllable())
                    .findFirst()
                    .orElse(null);
            if (config == null) {
                return null;
            }
            reportNode.newReportNode().withMessageTemplate("Controllable model %s selected".formatted(config.model())).add();
            return new DynamicModelConfig(config.model(), config.group(), groupType, properties);
        }
    }

    @AutoService(MultipleModelsResolver.class)
    public static class TestGeographicalTags implements MultipleModelsResolver {

        @Override
        public String getName() {
            return "TestGeographicalTags";
        }

        @Override
        public Function<Identifiable<?>, DynamicModelConfig> getMultipleModelsFunction(ReportNode reportNode) {
            ReportNode multipleModelsReportNode = reportNode.newReportNode()
                    .withMessageTemplate("Test geographical tags")
                    .add();
            return identifiable -> resolve(identifiable, multipleModelsReportNode);
        }

        private DynamicModelConfig resolve(Identifiable<?> identifiable, ReportNode reportNode) {
            if (identifiable instanceof Generator g) {
                if (g.getTerminal().getVoltageLevel().getNullableSubstation().getGeographicalTags().isEmpty()) {
                    reportNode.newReportNode()
                            .withMessageTemplate("Injection %s has no geographical tags: resolved to GeneratorPV".formatted(g.getId()))
                            .add();
                    return new DynamicModelConfig("GeneratorPV", "GPV",
                            List.of(new PropertyBuilder()
                                    .name("staticId")
                                    .value(g.getId())
                                    .type(PropertyType.STRING)
                                    .build()));
                } else {
                    reportNode.newReportNode()
                            .withMessageTemplate("Injection %s has geographical tag: resolved to GeneratorSynchronousFourWindings".formatted(g.getId()))
                            .add();
                    return new DynamicModelConfig("GeneratorSynchronousFourWindings", "GFW",
                            List.of(new PropertyBuilder()
                                    .name("staticId")
                                    .value(g.getId())
                                    .type(PropertyType.STRING)
                                    .build()));
                }
            }
            return null;
        }
    }
}

