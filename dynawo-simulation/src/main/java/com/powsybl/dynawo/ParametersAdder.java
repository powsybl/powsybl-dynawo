/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.powsybl.dynawo;

import com.powsybl.dynawo.parameters.ParametersSet;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
public final class ParametersAdder {

    private final DynawoSimulationParameters dynawoParameters;
    private final Consumer<ParametersSet> parametersConsumer;

    public ParametersAdder(DynawoSimulationParameters dynawoParameters, Consumer<ParametersSet> parametersConsumer) {
        this.dynawoParameters = Objects.requireNonNull(dynawoParameters);
        this.parametersConsumer = Objects.requireNonNull(parametersConsumer);
    }

    public ParametersSet addParametersSet(String parameterSetId, String... parameterToCopyIds) {
        ParametersSet parametersSet = new ParametersSet(parameterSetId);
        if (parameterToCopyIds.length != 0) {
            ParametersSet baseParameterSet = dynawoParameters.getNullableModelParameters(parameterSetId);
            if (baseParameterSet != null) {
                for (String paramId : parameterToCopyIds) {
                    if (baseParameterSet.hasParameter(paramId)) {
                        parametersSet.addParameter(baseParameterSet.getParameters().get(paramId));
                    }
                }
            }
        }
        parametersConsumer.accept(parametersSet);
        return parametersSet;
    }

}
