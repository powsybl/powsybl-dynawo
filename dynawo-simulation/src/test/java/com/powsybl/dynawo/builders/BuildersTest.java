/**
 * Copyright (c) 2024, RTE (http://www.rte-france.com/)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.dynawo.builders;

import com.powsybl.dynawo.commons.DynawoConstants;
import com.powsybl.dynawo.commons.DynawoVersion;
import com.powsybl.dynawo.models.automationsystems.TapChangerAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.TapChangerBlockingAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.UnderVoltageAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.overloadmanagments.DynamicOverloadManagementSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.overloadmanagments.DynamicTwoLevelOverloadManagementSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.phaseshifters.PhaseShifterIAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.phaseshifters.PhaseShifterPAutomationSystemBuilder;
import com.powsybl.dynawo.models.buses.InfiniteBusBuilder;
import com.powsybl.dynawo.models.buses.StandardBusBuilder;
import com.powsybl.dynawo.models.events.*;
import com.powsybl.dynawo.models.generators.*;
import com.powsybl.dynawo.models.generators.iec.IecBuilder;
import com.powsybl.dynawo.models.hvdc.HvdcPBuilder;
import com.powsybl.dynawo.models.hvdc.HvdcVscBuilder;
import com.powsybl.dynawo.models.lines.LineBuilder;
import com.powsybl.dynawo.models.loads.*;
import com.powsybl.dynawo.models.shunts.BaseShuntBuilder;
import com.powsybl.dynawo.models.svarcs.BaseStaticVarCompensatorBuilder;
import com.powsybl.dynawo.models.transformers.TransformerFixedRatioBuilder;
import com.powsybl.iidm.network.Network;
import com.powsybl.iidm.network.test.SvcTestCaseFactory;
import org.junit.jupiter.api.Test;

import java.util.Collection;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
class BuildersTest {

    private static final Network NETWORK = SvcTestCaseFactory.create();
    private static final String WRONG_LIB = "wrongLib";

    @Test
    void testWrongLibEquipments() {
        // Load
        assertNull(BaseLoadBuilder.of(NETWORK, WRONG_LIB));
        assertNull(LoadOneTransformerBuilder.of(NETWORK, WRONG_LIB));
        assertNull(LoadOneTransformerTapChangerBuilder.of(NETWORK, WRONG_LIB));
        assertNull(LoadTwoTransformersBuilder.of(NETWORK, WRONG_LIB));
        assertNull(LoadTwoTransformersTapChangersBuilder.of(NETWORK, WRONG_LIB));
        // Bus
        assertNull(StandardBusBuilder.of(NETWORK, WRONG_LIB));
        assertNull(InfiniteBusBuilder.of(NETWORK, WRONG_LIB));
        // Transformer
        assertNull(TransformerFixedRatioBuilder.of(NETWORK, WRONG_LIB));
        // Line
        assertNull(LineBuilder.of(NETWORK, WRONG_LIB));
        // Generator
        assertNull(BaseGeneratorBuilder.of(NETWORK, WRONG_LIB));
        assertNull(SynchronizedGeneratorBuilder.of(NETWORK, WRONG_LIB));
        assertNull(SynchronousGeneratorBuilder.of(NETWORK, WRONG_LIB));
        assertNull(InertialGridBuilder.of(NETWORK, WRONG_LIB));
        assertNull(WeccBuilder.of(NETWORK, WRONG_LIB));
        assertNull(IecBuilder.of(NETWORK, WRONG_LIB));
        assertNull(GridFormingConverterBuilder.of(NETWORK, WRONG_LIB));
        assertNull(SignalNGeneratorBuilder.of(NETWORK, WRONG_LIB));
        // HVDC
        assertNull(HvdcPBuilder.of(NETWORK, WRONG_LIB));
        assertNull(HvdcVscBuilder.of(NETWORK, WRONG_LIB));
        // Shunt
        assertNull(BaseShuntBuilder.of(NETWORK, WRONG_LIB));
        // Static var comp
        assertNull(BaseStaticVarCompensatorBuilder.of(NETWORK, WRONG_LIB));
    }

    @Test
    void testWrongLibAutomationSystem() {
        assertNull(UnderVoltageAutomationSystemBuilder.of(NETWORK, WRONG_LIB));
        assertNull(TapChangerBlockingAutomationSystemBuilder.of(NETWORK, WRONG_LIB));
        assertNull(TapChangerAutomationSystemBuilder.of(NETWORK, WRONG_LIB));
        assertNull(DynamicOverloadManagementSystemBuilder.of(NETWORK, WRONG_LIB));
        assertNull(DynamicTwoLevelOverloadManagementSystemBuilder.of(NETWORK, WRONG_LIB));
        assertNull(PhaseShifterIAutomationSystemBuilder.of(NETWORK, WRONG_LIB));
        assertNull(PhaseShifterPAutomationSystemBuilder.of(NETWORK, WRONG_LIB));
    }

    @Test
    void testNotInstantiableEquipment() {
        // Load
        assertNull(BaseLoadBuilder.of(NETWORK, getFirstModelName(BaseLoadBuilder::getSupportedModelInfos)).build());
        assertNull(LoadOneTransformerBuilder.of(NETWORK, getFirstModelName(LoadOneTransformerBuilder::getSupportedModelInfos)).build());
        assertNull(LoadOneTransformerTapChangerBuilder.of(NETWORK, getFirstModelName(LoadOneTransformerTapChangerBuilder::getSupportedModelInfos)).build());
        assertNull(LoadTwoTransformersBuilder.of(NETWORK, getFirstModelName(LoadTwoTransformersBuilder::getSupportedModelInfos)).build());
        assertNull(LoadTwoTransformersTapChangersBuilder.of(NETWORK, getFirstModelName(LoadTwoTransformersTapChangersBuilder::getSupportedModelInfos)).build());
        // Bus
        assertNull(StandardBusBuilder.of(NETWORK, getFirstModelName(StandardBusBuilder::getSupportedModelInfos)).build());
        assertNull(InfiniteBusBuilder.of(NETWORK, getFirstModelName(InfiniteBusBuilder::getSupportedModelInfos)).build());
        // Transformer
        assertNull(TransformerFixedRatioBuilder.of(NETWORK, getFirstModelName(TransformerFixedRatioBuilder::getSupportedModelInfos)).build());
        // Line
        assertNull(LineBuilder.of(NETWORK, getFirstModelName(LineBuilder::getSupportedModelInfos)).build());
        // Generator
        assertNull(BaseGeneratorBuilder.of(NETWORK, getFirstModelName(BaseGeneratorBuilder::getSupportedModelInfos)).build());
        assertNull(SynchronizedGeneratorBuilder.of(NETWORK, getFirstModelName(SynchronizedGeneratorBuilder::getSupportedModelInfos)).build());
        assertNull(SynchronousGeneratorBuilder.of(NETWORK, getFirstModelName(SynchronousGeneratorBuilder::getSupportedModelInfos)).build());
        assertNull(InertialGridBuilder.of(NETWORK, getFirstModelName(InertialGridBuilder::getSupportedModelInfos)).build());
        assertNull(WeccBuilder.of(NETWORK, getFirstModelName(WeccBuilder::getSupportedModelInfos)).build());
        assertNull(IecBuilder.of(NETWORK, getFirstModelName(WeccBuilder::getSupportedModelInfos)).build());
        assertNull(GridFormingConverterBuilder.of(NETWORK, getFirstModelName(GridFormingConverterBuilder::getSupportedModelInfos)).build());
        assertNull(SignalNGeneratorBuilder.of(NETWORK, getFirstModelName(SignalNGeneratorBuilder::getSupportedModelInfos)).build());
        // HVDC
        assertNull(HvdcPBuilder.of(NETWORK, getFirstModelName(HvdcPBuilder::getSupportedModelInfos)).build());
        assertNull(HvdcVscBuilder.of(NETWORK, getFirstModelName(HvdcVscBuilder::getSupportedModelInfos)).build());
        // Shunt
        assertNull(BaseShuntBuilder.of(NETWORK, getFirstModelName(BaseShuntBuilder::getSupportedModelInfos)).build());
        // Static var comp
        assertNull(BaseStaticVarCompensatorBuilder.of(NETWORK, getFirstModelName(BaseStaticVarCompensatorBuilder::getSupportedModelInfos)).build());
    }

    @Test
    void testNotInstantiableAutomationSystem() {
        assertNull(UnderVoltageAutomationSystemBuilder.of(NETWORK, getFirstModelName(UnderVoltageAutomationSystemBuilder::getSupportedModelInfos)).build());
        assertNull(TapChangerBlockingAutomationSystemBuilder.of(NETWORK, getFirstModelName(TapChangerBlockingAutomationSystemBuilder::getSupportedModelInfos)).build());
        assertNull(TapChangerAutomationSystemBuilder.of(NETWORK, getFirstModelName(TapChangerAutomationSystemBuilder::getSupportedModelInfos)).build());
        assertNull(DynamicOverloadManagementSystemBuilder.of(NETWORK, getFirstModelName(DynamicOverloadManagementSystemBuilder::getSupportedModelInfos)).build());
        assertNull(DynamicTwoLevelOverloadManagementSystemBuilder.of(NETWORK, getFirstModelName(DynamicTwoLevelOverloadManagementSystemBuilder::getSupportedModelInfos)).build());
        assertNull(PhaseShifterIAutomationSystemBuilder.of(NETWORK, getFirstModelName(PhaseShifterIAutomationSystemBuilder::getSupportedModelInfos)).build());
        assertNull(PhaseShifterPAutomationSystemBuilder.of(NETWORK, getFirstModelName(PhaseShifterPAutomationSystemBuilder::getSupportedModelInfos)).build());
    }

    private String getFirstModelName(Function<DynawoVersion, Collection<ModelInfo>> modelInfosFunction) {
        return modelInfosFunction.apply(DynawoConstants.CURRENT_VERSION).iterator().next().name();
    }

    @Test
    void testNotInstantiableEvent() {
        assertNull(EventActivePowerVariationBuilder.of(NETWORK).build());
        assertNull(NodeFaultEventBuilder.of(NETWORK).build());
        assertNull(EventDisconnectionBuilder.of(NETWORK).build());
        assertNull(EventReactivePowerVariationBuilder.of(NETWORK).build());
        assertNull(EventReferenceVoltageVariationBuilder.of(NETWORK).build());
        assertNull(EventOpenSwitchBuilder.of(NETWORK).build());
        assertNull(EventCloseSwitchBuilder.of(NETWORK).build());
    }
}
