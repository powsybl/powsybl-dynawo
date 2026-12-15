/**
 * Copyright (c) 2020, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.powsybl.dynawo.models.events;

import com.powsybl.dynawo.ParametersAdder;
import com.powsybl.dynawo.builders.EventModelInfo;
import com.powsybl.dynawo.models.VarConnection;
import com.powsybl.dynawo.models.automationsystems.BranchModel;
import com.powsybl.dynawo.models.macroconnections.MacroConnectionsAdder;
import com.powsybl.dynawo.models.versionablevariable.VersionableHandler;
import com.powsybl.dynawo.parameters.ParametersSet;
import com.powsybl.iidm.network.Branch;

import java.util.List;

import static com.powsybl.dynawo.models.versionablevariable.GlobalVersionableVariables.VARIABLE_VALUE;
import static com.powsybl.dynawo.parameters.ParameterType.BOOL;
import static com.powsybl.dynawo.parameters.ParameterType.DOUBLE;

/**
 * @author Marcos de Miguel {@literal <demiguelm at aia.es>}
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
public class EventBranchDisconnection extends AbstractEvent {

    private final ConnectionActionSide side;

    protected EventBranchDisconnection(String eventId, Branch<?> equipment, EventModelInfo eventModelInfo, double startTime, ConnectionActionSide side) {
        super(eventId, equipment, eventModelInfo, startTime);
        this.side = side;
    }

    private List<VarConnection> getVarConnectionsWith(BranchModel connected) {
        return List.of(new VarConnection(VersionableHandler.getInstance().getCurrentVariable(VARIABLE_VALUE, "event_state1"), connected.getStateValueVarName()));
    }

    @Override
    public void createMacroConnections(MacroConnectionsAdder adder) {
        adder.createMacroConnections(this, getEquipment(), BranchModel.class, this::getVarConnectionsWith);
    }

    @Override
    public void createDynamicModelParameters(ParametersAdder parametersAdder) {
        ParametersSet paramSet = parametersAdder.addParametersSet(getParameterSetId());
        paramSet.addParameter("event_tEvent", DOUBLE, Double.toString(getStartTime()));
        if (side.disconnect()) {
            paramSet.addParameter("event_disconnectOrigin", BOOL, Boolean.toString(side.onSideOne()));
            paramSet.addParameter("event_disconnectExtremity", BOOL, Boolean.toString(side.onSideTwo()));
        } else {
            paramSet.addParameter("event_connectOrigin", BOOL, Boolean.toString(side.onSideOne()));
            paramSet.addParameter("event_connectExtremity", BOOL, Boolean.toString(side.onSideTwo()));
        }
    }

    @Override
    public String getLib() {
        return side.disconnect() ? "EventQuadripoleDisconnection" : "EventQuadripoleConnection";
    }
}
