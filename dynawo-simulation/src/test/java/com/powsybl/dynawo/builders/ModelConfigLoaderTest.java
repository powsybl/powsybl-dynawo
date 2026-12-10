/**
 * Copyright (c) 2024, RTE (http://www.rte-france.com/)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.dynawo.builders;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.powsybl.commons.PowsyblException;
import com.powsybl.commons.report.ReportNode;
import com.powsybl.dynawo.commons.DynawoVersion;
import com.powsybl.dynawo.models.VarMapping;
import com.powsybl.dynawo.models.generators.BaseGeneratorBuilder;
import com.powsybl.dynawo.models.lines.LineBuilder;
import com.powsybl.iidm.network.Network;
import com.powsybl.iidm.network.test.NoEquipmentNetworkFactory;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;

/**
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
class ModelConfigLoaderTest {

    @Test
    void loadConfigTest() throws IOException {
        String json = """
                {
                    "miscGenerators": {
                        "libs": [
                            {
                              "lib": "PhotovoltaicsWeccCurrentSource",
                              "alias": "Wecc",
                              "internalModelPrefix": "WTG4A",
                              "properties": [
                                "SYNCHRONIZED"
                              ],
                              "minVersion": "1.3.0",
                              "maxVersion": "1.4.0",
                              "endCause": "Deleted",
                              "doc": "Photovoltaics Wecc generator",
                              "macroStaticRef": [
                                {
                                  "dynamicVar":"wecc_state",
                                  "staticVar":"state"
                                }
                              ],
                              "variablePrefix": [
                                {
                                  "variable":"terminal",
                                  "prefix":"WT"
                                }
                              ]
                            },
                            {
                              "lib": "WT4BWeccCurrentSource",
                              "properties": [
                                "SYNCHRONIZED",
                                "CONTROLLABLE"
                              ]
                            },
                            {
                              "lib": "WT4AWeccCurrentSource",
                              "doc": "WT4A Wecc generator",
                              "minVersion": "1.6.0"
                            }
                        ]
                    }
                }""";

        ObjectMapper objectMapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addDeserializer(Map.class, new ModelConfigsJsonDeserializer());
        objectMapper.registerModule(module);
        Map<String, ModelConfigs> configs = objectMapper.readValue(json, new TypeReference<>() {
        });
        assertThat(configs.keySet()).containsExactly("miscGenerators");
        ModelConfigs synchroGens = configs.get("miscGenerators");
        assertThat(synchroGens.getModelsName()).containsExactly(
                "WT4AWeccCurrentSource",
                "WT4BWeccCurrentSource",
                "Wecc");

        // Expected models
        ModelConfig defaultModel = new ModelConfig("WT4BWeccCurrentSource", List.of("SYNCHRONIZED", "CONTROLLABLE"));
        ModelConfig baseModel = new ModelConfig("WT4AWeccCurrentSource", null, null, Collections.emptyList(), "WT4A Wecc generator", new VersionInterval(new DynawoVersion(1, 6, 0)));
        ModelConfig completeModel = new ModelConfig("PhotovoltaicsWeccCurrentSource", "Wecc", "WTG4A", List.of("SYNCHRONIZED"), "Photovoltaics Wecc generator",
                new VersionInterval(new DynawoVersion(1, 3, 0), new DynawoVersion(1, 4, 0), "Deleted"),
                List.of(new VarMapping("wecc_state", "state")),
                Map.of("terminal", "WT_terminal"));

        assertThat(synchroGens.getModelInfos())
                .containsExactly(baseModel, defaultModel, completeModel)
                // Check formatted info
                .map(ModelInfo::formattedInfo)
                .containsExactly(
                    "WT4AWeccCurrentSource: WT4A Wecc generator (Dynawo Version 1.6.0)",
                    "WT4BWeccCurrentSource (Dynawo Version 1.5.0)",
                    "Wecc (PhotovoltaicsWeccCurrentSource): Photovoltaics Wecc generator (Dynawo Version 1.3.0 - 1.4.0 (Deleted))");
        assertThat(synchroGens.getModelInfos(DynawoVersion.createFromString("1.5.0")))
                .map(ModelInfo::name)
                .hasSize(1)
                .containsExactly("WT4BWeccCurrentSource");
    }

    @Test
    void mergeModelConfigs() {
        ModelConfig modelConfigA = new ModelConfig("AA");
        ModelConfigs modelConfigs1 = new ModelConfigs("CAT_1", new TreeMap<>(Map.of(modelConfigA.name(), modelConfigA)));

        ModelConfig modelConfigB = new ModelConfig("BB");
        ModelConfig modelConfigC = new ModelConfig("CC");
        ModelConfigs modelConfigs2 = new ModelConfigs("CAT_2", new TreeMap<>(Map.of(modelConfigB.name(), modelConfigB, modelConfigC.name(), modelConfigC)));

        modelConfigs1.addModelConfigs(modelConfigs2);
        assertThat(modelConfigs1.getModelInfos()).containsExactly(modelConfigA, modelConfigB, modelConfigC);

        ModelConfigs modelConfigs3 = new ModelConfigs("CAT_3", new TreeMap<>(Map.of(modelConfigC.name(), modelConfigC)));
        ModelConfigs modelConfigs4 = new ModelConfigs("CAT_4", new TreeMap<>(Map.of(modelConfigA.name(), modelConfigA)));
        modelConfigs3.addModelConfigs(modelConfigs4);
        assertThat(modelConfigs3.getModelInfos()).containsExactly(modelConfigA, modelConfigC);
    }

    @Test
    void loadAdditionalModels() throws URISyntaxException {
        Path additionalModels = Path.of(Objects.requireNonNull(getClass().getResource("/additionalModels.json")).toURI());
        Network network = NoEquipmentNetworkFactory.create();
        ModelConfigsHandler handler = ModelConfigsHandler.getInstance();
        int baseGenNumber = BaseGeneratorBuilder.getSupportedModelInfos().size();
        int baseLineNumber = LineBuilder.getSupportedModelInfos().size();
        handler.addModels(new AdditionalModelConfigLoader(additionalModels));

        assertThat(BaseGeneratorBuilder.getSupportedModelInfos())
                .hasSize(baseGenNumber + 2)
                .contains(new ModelConfig("AdditionalGenerator1"), new ModelConfig("AdditionalGenerator2"));
        assertNotNull(handler.getModelBuilder(network, "AdditionalGenerator1", ReportNode.NO_OP));
        assertNotNull(handler.getModelBuilder(network, "AdditionalGenerator2", ReportNode.NO_OP));

        assertThat(LineBuilder.getSupportedModelInfos())
                .hasSize(baseLineNumber + 1)
                .contains(new ModelConfig("AdditionalLine"));
        assertNotNull(handler.getModelBuilder(network, "AdditionalLine", ReportNode.NO_OP));
    }

    @Test
    void additionalModelsFileNotFound() {
        ModelConfigsHandler handler = ModelConfigsHandler.getInstance();
        AdditionalModelConfigLoader loader = new AdditionalModelConfigLoader(Path.of("wrongPath"));
        assertThatThrownBy(() -> handler.addModels(loader))
                .isInstanceOf(PowsyblException.class)
                .hasMessage("Additional dynamic models configuration file not found");

    }

    @Test
    void readError() {
        String wrongJson = """
                {
                    "miscGenerators": {
                        "errField": "test"
                        "libs": [
                            {
                              "lib": "WT4AWeccCurrentSource",
                              "doc": "WT4A Wecc generator"
                                                          }
                        ]
                    }
                }""";
        ObjectMapper objectMapper = new ObjectMapper();
        SimpleModule module = new SimpleModule();
        module.addDeserializer(Map.class, new ModelConfigsJsonDeserializer());
        objectMapper.registerModule(module);
        TypeReference<Map<String, ModelConfigs>> typeReference = new TypeReference<>() {
        };

        assertThatThrownBy(() -> objectMapper.readValue(wrongJson, typeReference))
                .isInstanceOf(PowsyblException.class)
                .hasMessage("Unexpected field errField");
    }
}
