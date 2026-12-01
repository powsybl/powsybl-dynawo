/**
 * Copyright (c) 2020, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.powsybl.dynawo;

import com.powsybl.commons.report.ReportNode;
import com.powsybl.dynamicsimulation.DynamicSimulationParameters;
import com.powsybl.dynamicsimulation.OutputVariable;
import com.powsybl.dynawo.builders.BuilderReports;
import com.powsybl.dynawo.commons.DynawoVersion;
import com.powsybl.dynawo.models.BlackBoxModel;
import com.powsybl.dynawo.models.events.ContextDependentEvent;
import com.powsybl.dynawo.models.events.SeriesEvent;
import com.powsybl.dynawo.models.utils.EnergizedUtils;
import com.powsybl.dynawo.outputvariables.DynawoOutputVariable;
import com.powsybl.dynawo.parameters.ParametersSet;
import com.powsybl.dynawo.xml.DynawoData;
import com.powsybl.iidm.network.Identifiable;
import com.powsybl.iidm.network.Network;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * @author Marcos de Miguel {@literal <demiguelm at aia.es>}
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
public class DynawoSimulationContext {

    protected final Network network;
    private final String workingVariantId;
    private final DynawoSimulationParameters dynawoSimulationParameters;
    private final Map<OutputVariable.OutputType, List<OutputVariable>> outputVariables;
    private final List<ParametersSet> dynamicModelsParameters;
    private final SimulationModels simulationModels;
    private final FinalStepModels finalStepModels;
    private final SimulationTime simulationTime;
    private final SimulationTime finalStepTime;
    protected final DynawoVersion dynawoVersion;

    public static class Builder extends AbstractContextBuilder<Builder> {
        private List<OutputVariable> outputVariablesList = List.of();

        public Builder(Network network, List<BlackBoxModel> dynamicModels) {
            super(network, dynamicModels);
        }

        public Builder dynamicSimulationParameters(DynamicSimulationParameters parameters) {
            this.simulationParameters = Objects.requireNonNull(parameters);
            return self();
        }

        public Builder eventModels(List<BlackBoxModel> eventModels) {
            this.eventModels = eventModels;
            return self();
        }

        public Builder outputVariables(List<OutputVariable> outputVariables) {
            this.outputVariablesList = Objects.requireNonNull(outputVariables);
            return self();
        }

        public Builder finalStepConfig(FinalStepConfig finalStepConfig) {
            this.finalStepConfig = Objects.requireNonNull(finalStepConfig);
            return self();
        }

        private Map<OutputVariable.OutputType, List<OutputVariable>> resolveAndGroupOutputVariables() {
            return outputVariablesList.stream()
                    .map(ov -> {
                        if (!(ov instanceof DynawoOutputVariable dynawoOv)) {
                            return ov;
                        }
                        BlackBoxModel model = blackBoxModelSupplier.getDynamicModel(dynawoOv.getModelId());
                        if (model == null) {
                            dynawoOv.setDefault();
                            return dynawoOv;
                        }
                        return model.isConnected() ? dynawoOv : null;
                    })
                    .filter(Objects::nonNull)
                    .collect(Collectors.groupingBy(OutputVariable::getOutputType));
        }

        @Override
        protected void setupData() {
            super.setupData();
            Predicate<BlackBoxModel> seriesEventPredicate = checkSeriesEvents(eventModels, reportNode);
            eventModels = eventModels.stream()
                    .filter(distinctByDynamicId(reportNode)
                            .and(supportedVersion(dynawoVersion, reportNode))
                            .and(seriesEventPredicate))
                    .toList();
            // Late init on ContextDependentEvents
            eventModels.stream()
                    .filter(ContextDependentEvent.class::isInstance)
                    .map(ContextDependentEvent.class::cast)
                    .forEach(e -> e.setEquipmentModelType(blackBoxModelSupplier.hasDynamicModel(e.getEquipment())));
        }

        private static Predicate<BlackBoxModel> checkSeriesEvents(List<BlackBoxModel> eventModels, ReportNode reportNode) {
            ReportNode eventCheckReportNode = DynawoSimulationReports.createSeriesEventCheckReportNode(reportNode);
            Set<String> errorEventIds = new HashSet<>();
            Map<Identifiable<?>, List<SeriesEvent>> eventsByEquipment = eventModels.stream()
                    .filter(SeriesEvent.class::isInstance)
                    .map(SeriesEvent.class::cast)
                    .collect(Collectors.groupingBy(SeriesEvent::getEquipment,
                            Collectors.collectingAndThen(Collectors.toList(), events -> events.stream()
                                    .sorted(Comparator.comparingDouble(SeriesEvent::getStartTime))
                                    .toList())));

            for (List<SeriesEvent> equipmentEvents : eventsByEquipment.values()) {
                SeriesEvent firstEvent = equipmentEvents.getFirst();
                if (firstEvent.isDisconnect() == EnergizedUtils.isEnergizedAndInMainConnectedComponentIdentifiable(firstEvent.getEquipment())) {
                    //TODO refactor
                    BuilderReports.reportNotEnergized(eventCheckReportNode, "staticId", firstEvent.getEquipmentId());
                    errorEventIds.addAll(equipmentEvents.stream().map(SeriesEvent::getDynamicModelId).toList());
                    break;
                }
                for (int i = 1; i < equipmentEvents.size(); i++) {
                    SeriesEvent previousEvent = equipmentEvents.get(i - 1);
                    SeriesEvent currentEvent = equipmentEvents.get(i);
                    if (previousEvent.isDisconnect() == currentEvent.isDisconnect()) {
                        DynawoSimulationReports.reportInconsistentSeriesEvents(reportNode, currentEvent.getEquipmentId(),
                                previousEvent.getStartTime(), currentEvent.getStartTime());
                        for (int j = i; j < equipmentEvents.size(); j++)  {
                            errorEventIds.add(equipmentEvents.get(j).getDynamicModelId());
                        }
                        break;
                    }
                }
            }
            return bbm -> errorEventIds.contains(bbm.getDynamicModelId());
        }

        @Override
        protected void setup() {
            super.setup();
            outputVariables = resolveAndGroupOutputVariables();
        }

        @Override
        protected Builder self() {
            return this;
        }

        @Override
        public DynawoSimulationContext build() {
            setup();
            return new DynawoSimulationContext(this);
        }
    }

    protected DynawoSimulationContext(AbstractContextBuilder<?> builder) {
        this.network = builder.network;
        this.workingVariantId = builder.workingVariantId;
        this.dynawoSimulationParameters = builder.dynawoParameters;
        this.simulationTime = builder.simulationTime;
        this.finalStepTime = builder.finalStepTime;
        this.dynamicModelsParameters = builder.dynamicModelsParameters;
        this.outputVariables = builder.outputVariables;
        this.simulationModels = builder.simulationModels;
        this.finalStepModels = builder.finalStepModels;
        this.dynawoVersion = builder.dynawoVersion;
    }

    public Network getNetwork() {
        return network;
    }

    public String getWorkingVariantId() {
        return workingVariantId;
    }

    public SimulationTime getSimulationTime() {
        return simulationTime;
    }

    public SimulationTime getFinalStepSimulationTime() {
        return finalStepTime;
    }

    public DynawoSimulationParameters getDynawoSimulationParameters() {
        return dynawoSimulationParameters;
    }

    public List<BlackBoxModel> getBlackBoxDynamicModels() {
        return simulationModels.getBlackBoxDynamicModels();
    }

    public List<BlackBoxModel> getBlackBoxEventModels() {
        return simulationModels.getBlackBoxEventModels();
    }

    public List<OutputVariable> getOutputVariables(OutputVariable.OutputType type) {
        return outputVariables.get(type);
    }

    public boolean withCurveVariables() {
        return outputVariables.containsKey(OutputVariable.OutputType.CURVE);
    }

    public boolean withFsvVariables() {
        return outputVariables.containsKey(OutputVariable.OutputType.FINAL_STATE);
    }

    public boolean withConstraints() {
        return false;
    }

    public List<ParametersSet> getDynamicModelsParameters() {
        return dynamicModelsParameters;
    }

    public String getSimulationParFile() {
        return getNetwork().getId() + ".par";
    }

    public DynawoData getSimulationDydData() {
        return simulationModels;
    }

    public Optional<DynawoData> getFinalStepDydData() {
        return Optional.ofNullable(finalStepModels);
    }

    public DynawoVersion getCurrentDynawoVersion() {
        return dynawoVersion;
    }

    public List<ParametersSet> getNetworkParameters() {
        return List.of(getDynawoSimulationParameters().getNetworkParameters());
    }

    public String getNetworkParameterSetId() {
        return getDynawoSimulationParameters().getNetworkParameters().getId();
    }

    public String getFinalStepNetworkParameterSetId() {
        return getNetworkParameterSetId();
    }
}
