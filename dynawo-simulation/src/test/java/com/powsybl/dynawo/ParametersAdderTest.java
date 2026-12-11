/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 */
package com.powsybl.dynawo;

import com.powsybl.dynawo.parameters.ParameterType;
import com.powsybl.dynawo.parameters.ParametersSet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
class ParametersAdderTest {

    @Test
    void copiesOnlyRequestedParametersFromMatchingParameterSet() {
        DynawoSimulationParameters dynawoParameters = new DynawoSimulationParameters();
        ParametersSet source = new ParametersSet("model");
        source.addParameter("copied", ParameterType.DOUBLE, "1.5");
        source.addParameter("notCopied", ParameterType.BOOL, "true");
        dynawoParameters.addModelParameters(source);
        List<ParametersSet> addedParameters = new ArrayList<>();
        ParametersAdder parametersAdder = new ParametersAdder(dynawoParameters, addedParameters::add);

        ParametersSet result = parametersAdder.addParametersSet("model", "copied", "missing");
        result.addParameter("generated", ParameterType.INT, "2");

        assertEquals(1, addedParameters.size());
        assertSame(result, addedParameters.getFirst());
        assertEquals(2, result.getParameters().size());
        assertEquals(1.5, result.getDouble("copied"), 1e-6);
        assertEquals(2, result.getInt("generated"));
        assertFalse(result.hasParameter("notCopied"));
        assertFalse(result.hasParameter("missing"));
    }

    @Test
    void createsEmptySetWhenMatchingSourceSetDoesNotExist() {
        DynawoSimulationParameters dynawoParameters = new DynawoSimulationParameters();
        ParametersSet otherSource = new ParametersSet("other");
        otherSource.addParameter("copied", ParameterType.DOUBLE, "1.5");
        dynawoParameters.addModelParameters(otherSource);

        ParametersSet result = new ParametersAdder(dynawoParameters, ignored -> { })
                .addParametersSet("model", "copied");

        assertEquals("model", result.getId());
        assertTrue(result.getParameters().isEmpty());
    }
}
