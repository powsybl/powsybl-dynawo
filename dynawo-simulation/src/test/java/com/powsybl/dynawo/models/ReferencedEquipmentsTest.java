/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.dynawo.models;

import com.powsybl.commons.report.ReportNode;
import com.powsybl.dynawo.BlackBoxModelSupplier;
import com.powsybl.dynawo.builders.BuildersUtil;
import com.powsybl.dynawo.models.automationsystems.TapChangerAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.TapChangerBlockingAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.UnderVoltageAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.overloadmanagments.DynamicOverloadManagementSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.overloadmanagments.DynamicTwoLevelOverloadManagementSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.phaseshifters.PhaseShifterBlockingIAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.phaseshifters.PhaseShifterIAutomationSystemBuilder;
import com.powsybl.dynawo.models.automationsystems.phaseshifters.PhaseShifterPAutomationSystemBuilder;
import com.powsybl.dynawo.models.events.EventDisconnectionBuilder;
import com.powsybl.dynawo.models.frequencysynchronizers.SignalN;
import com.powsybl.dynawo.models.loads.BaseLoadBuilder;
import com.powsybl.dynawo.models.macroconnections.MacroConnectionsAdder;
import com.powsybl.dynawo.models.transformers.TransformerFixedRatioBuilder;
import com.powsybl.iidm.network.*;
import com.powsybl.iidm.network.test.EurostagTutorialExample1Factory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
class ReferencedEquipmentsTest {

    private Network network;
    private Generator gen;
    private Load load;
    private TwoWindingsTransformer tfo;

    @BeforeEach
    void setUp() {
        network = EurostagTutorialExample1Factory.createWithLFResults();
        gen = network.getGenerator("GEN");
        load = network.getLoad("LOAD");
        tfo = network.getTwoWindingsTransformer("NGEN_NHV1");
    }

    @Test
    void testDefaultImplementation() {
        BlackBoxModel model = new SignalN(List.of(), "parameters.par");
        assertFalse(model.hasReferencedEquipments(equipmentSet(load)));
    }

    @Test
    void testEquipmentModel() {
        BlackBoxModel model = BaseLoadBuilder.of(network)
                .staticId("LOAD")
                .build();

        assertReference(model, load, gen);
    }

    @Test
    void testEvent() {
        BlackBoxModel model = EventDisconnectionBuilder.of(network)
                .staticId("NHV1_NHV2_1")
                .startTime(1)
                .build();

        assertReference(model, network.getLine("NHV1_NHV2_1"), gen);
    }

    @Test
    void testSingleEquipmentAutomationSystems() {
        network.getTwoWindingsTransformer("NGEN_NHV1").newPhaseTapChanger()
                .setTapPosition(0)
                .beginStep().setR(1.0).setX(2.0).setG(3.0).setB(4.0).setAlpha(5.0).setRho(6.0).endStep()
                .add();
        BlackBoxModel tapChanger = TapChangerAutomationSystemBuilder.of(network)
                .dynamicModelId("tapChanger")
                .staticId("LOAD")
                .build();
        BlackBoxModel underVoltage = UnderVoltageAutomationSystemBuilder.of(network)
                .dynamicModelId("underVoltage")
                .generator("GEN")
                .build();
        BlackBoxModel phaseShifterI = PhaseShifterIAutomationSystemBuilder.of(network)
                .dynamicModelId("phaseShifterI")
                .transformer("NGEN_NHV1")
                .build();
        BlackBoxModel phaseShifterP = PhaseShifterPAutomationSystemBuilder.of(network)
                .dynamicModelId("phaseShifterP")
                .transformer("NGEN_NHV1")
                .build();

        assertReference(tapChanger, load, gen);
        assertReference(underVoltage, gen, load);
        assertReference(phaseShifterI, tfo, load);
        assertReference(phaseShifterP, tfo, load);
    }

    @Test
    void testTapChangerBlocking() {
        BlackBoxModel model = TapChangerBlockingAutomationSystemBuilder.of(network)
                .dynamicModelId("tapChangerBlocking")
                .transformers("NGEN_NHV1", "LOAD")
                .uMeasurements("NHV1")
                .build();
        Identifiable<?> measurementPoint = BuildersUtil.getActionConnectionPoint(network, "NHV1");

        assertTrue(model.hasReferencedEquipments(equipmentSet(tfo)));
        assertTrue(model.hasReferencedEquipments(equipmentSet(load)));
        assertTrue(model.hasReferencedEquipments(equipmentSet(measurementPoint)));
        assertFalse(model.hasReferencedEquipments(equipmentSet(gen)));
    }

    @Test
    void testOverloadManagement() {
        BlackBoxModel model = DynamicOverloadManagementSystemBuilder.of(network)
                .dynamicModelId("overloadManagement")
                .iMeasurement("NHV1_NHV2_1")
                .iMeasurementSide(TwoSides.ONE)
                .controlledBranch("NGEN_NHV1")
                .build();
        Identifiable<?> measuredBranch = network.getLine("NHV1_NHV2_1");
        Identifiable<?> controlledBranch = tfo;

        assertTrue(model.hasReferencedEquipments(equipmentSet(measuredBranch, controlledBranch)));
        assertFalse(model.hasReferencedEquipments(equipmentSet(measuredBranch)));
        assertFalse(model.hasReferencedEquipments(equipmentSet(controlledBranch)));
    }

    @Test
    void testTwoLevelOverloadManagement() {
        BlackBoxModel model = DynamicTwoLevelOverloadManagementSystemBuilder.of(network)
                .dynamicModelId("twoLevelOverloadManagement")
                .iMeasurement1("NHV1_NHV2_1")
                .iMeasurement1Side(TwoSides.ONE)
                .iMeasurement2("NHV1_NHV2_2")
                .iMeasurement2Side(TwoSides.ONE)
                .controlledBranch("NGEN_NHV1")
                .build();
        Identifiable<?> measuredBranch1 = network.getLine("NHV1_NHV2_1");
        Identifiable<?> measuredBranch2 = network.getLine("NHV1_NHV2_2");
        Identifiable<?> controlledBranch = tfo;

        assertTrue(model.hasReferencedEquipments(equipmentSet(measuredBranch1, measuredBranch2, controlledBranch)));
        assertFalse(model.hasReferencedEquipments(equipmentSet(measuredBranch1, controlledBranch)));
        assertFalse(model.hasReferencedEquipments(equipmentSet(measuredBranch2, controlledBranch)));
        assertFalse(model.hasReferencedEquipments(equipmentSet(measuredBranch1, measuredBranch2)));
    }

    @Test
    void testPhaseShifterBlocking() {
        network.getTwoWindingsTransformer("NGEN_NHV1").newPhaseTapChanger()
                .setTapPosition(0)
                .beginStep().setR(1.0).setX(2.0).setG(3.0).setB(4.0).setAlpha(5.0).setRho(6.0).endStep()
                .add();
        BlackBoxModel phaseShifter = PhaseShifterIAutomationSystemBuilder.of(network)
                .dynamicModelId("phaseShifter")
                .transformer("NGEN_NHV1")
                .build();
        BlackBoxModel transformer = TransformerFixedRatioBuilder.of(network)
                .staticId("NGEN_NHV1")
                .build();
        BlackBoxModel model = PhaseShifterBlockingIAutomationSystemBuilder.of(network)
                .dynamicModelId("phaseShifterBlocking")
                .phaseShifterId("phaseShifter")
                .build();
        MacroConnectionsAdder adder = new MacroConnectionsAdder(
                BlackBoxModelSupplier.createFrom(List.of(phaseShifter, transformer)),
                macroConnect -> { },
                (macroConnectorId, macroConnectorFactory) -> macroConnectorFactory.apply(macroConnectorId),
                ReportNode.NO_OP);

        model.createMacroConnections(adder);

        assertReference(model, tfo, load);
    }

    private static void assertReference(BlackBoxModel model, Identifiable<?> referencedEquipment, Identifiable<?> unrelatedEquipment) {
        assertTrue(model.hasReferencedEquipments(equipmentSet(referencedEquipment)));
        assertFalse(model.hasReferencedEquipments(equipmentSet(unrelatedEquipment)));
    }

    private static Set<Identifiable<?>> equipmentSet(Identifiable<?>... equipments) {
        return Set.of(equipments);
    }
}
