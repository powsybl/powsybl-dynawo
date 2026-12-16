/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.dynawo.commons;

import com.powsybl.dynawo.commons.loadmerge.LoadsMerger;
import com.powsybl.iidm.network.Network;
import com.powsybl.iidm.network.VariantManager;
import com.powsybl.iidm.network.VariantManagerConstants;
import com.powsybl.iidm.network.test.EurostagTutorialExample1Factory;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * @author Florentine Rosiere {@literal <florentine.rosiere at rte-france.com>}
 */
class NetworkCopyUtilsTest {

    private static final String VARIANT_ID = "variant";

    @Test
    void copyNetwork() {
        Network network = EurostagTutorialExample1Factory.create();
        Network copy = NetworkCopyUtils.copy(network);
        assertThat(copy).isNotSameAs(network);
        assertThat(copy.getBusBreakerView().getBuses()).hasSize(4);
    }

    @Test
    void copyNetworkWithMultiThreadVariantAccess() {
        Network network = createMultiThreadNetwork();
        Network copy = NetworkCopyUtils.copy(network);
        assertThat(copy).isNotSameAs(network);
        assertThat(copy.getBusBreakerView().getBus("NHV1").getV()).isEqualTo(500.);
    }

    @Test
    void mergeLoadsWithMultiThreadVariantAccess() {
        Network network = createMultiThreadNetwork();
        Network mergedLoadsNetwork = LoadsMerger.mergeLoads(network);
        assertThat(mergedLoadsNetwork).isNotSameAs(network);
        assertThat(mergedLoadsNetwork.getBusBreakerView().getBus("NHV1").getV()).isEqualTo(500.);
    }

    /**
     * Network in multi-thread variant access mode, as set by the security analysis tool,
     * working on a variant different from the initial one
     */
    private static Network createMultiThreadNetwork() {
        Network network = EurostagTutorialExample1Factory.create();
        VariantManager variantManager = network.getVariantManager();
        variantManager.cloneVariant(VariantManagerConstants.INITIAL_VARIANT_ID, VARIANT_ID);
        variantManager.allowVariantMultiThreadAccess(true);
        variantManager.setWorkingVariant(VARIANT_ID);
        network.getBusBreakerView().getBus("NHV1").setV(500.);
        return network;
    }
}
