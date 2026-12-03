/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.dynawo.suppliers.dynamicmodels;

import com.powsybl.commons.report.ReportNode;
import com.powsybl.iidm.network.Identifiable;

import java.util.function.Function;

/**
 * Resolver for multiple models, used to determine which equipment identifiers
 * should be assigned a specific dynamic model.
 *
 * @author Laurent Issertial {@literal <laurent.issertial at rte-france.com>}
 */
public interface MultipleModelsResolver {

    String getName();

    Function<Identifiable<?>, DynamicModelConfig> getMultipleModelsFunction(ReportNode reportNode);

    default Function<Identifiable<?>, DynamicModelConfig> getMultipleModelsFunction() {
        return getMultipleModelsFunction(ReportNode.NO_OP);
    }
}
