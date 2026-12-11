/**
 * Copyright (c) 2023, RTE (http://www.rte-france.com/)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.dynawo.xml;

import com.powsybl.dynawo.DynawoSimulationConstants;
import com.powsybl.dynawo.models.generators.SynchronizedGeneratorBuilder;
import com.powsybl.dynawo.models.generators.SynchronousGeneratorBuilder;
import com.powsybl.dynawo.parameters.ParameterType;
import com.powsybl.dynawo.parameters.ParametersSet;
import com.powsybl.iidm.network.test.EurostagTutorialExample1Factory;
import org.junit.jupiter.api.Test;
import org.xml.sax.SAXException;

import java.io.IOException;

/**
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
class OmegaRefModelXmlTest extends AbstractDynamicModelXmlTest {

    @Override
    protected void setupNetwork() {
        network = EurostagTutorialExample1Factory.createWithMultipleConnectedComponents();
        network.getGenerator("GEN").setRatedS(1000);
    }

    @Override
    protected void setupDynawoSimulationParameters() {
        super.setupDynawoSimulationParameters();
        ParametersSet parametersSet = new ParametersSet("FREQ_SYNC_PAR");
        parametersSet.addParameter("omegaRefMax", ParameterType.DOUBLE, "1.1");
        parametersSet.addParameter("omegaRefMin", ParameterType.DOUBLE, "0.9");
        dynawoParameters.addModelParameters(parametersSet);
    }

    @Override
    protected void addDynamicModels() {
        dynamicModels.add(SynchronousGeneratorBuilder.of(network, "GeneratorSynchronousFourWindingsPmConstVRNordic")
                .staticId("GEN")
                .parameterSetId("GSFW2")
                .build());
        dynamicModels.add(SynchronizedGeneratorBuilder.of(network, "GeneratorPQ")
                .staticId("GEN2")
                .parameterSetId("GPQ")
                .build());
        dynamicModels.add(SynchronousGeneratorBuilder.of(network, "GeneratorSynchronousThreeWindingsPmConstVRNordic")
                .staticId("GEN3")
                .parameterSetId("GSTW")
                .build());
    }

    @Test
    void writeModel() throws SAXException, IOException {
        DydXml.write(tmpDir, context.getSimulationDydData());
        ParametersXml.write(tmpDir, context);
        validate("dyd.xsd", "omega_ref_dyd.xml", tmpDir.resolve(DynawoSimulationConstants.DYD_FILENAME));
        validate("parameters.xsd", "omega_ref_par.xml", tmpDir.resolve(context.getSimulationParFile()));
    }
}
