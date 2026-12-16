/**
 * Copyright (c) 2026, RTE (http://www.rte-france.com)
 * This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/.
 * SPDX-License-Identifier: MPL-2.0
 */
package com.powsybl.dynawo.commons;

import com.powsybl.iidm.network.Network;
import com.powsybl.iidm.network.NetworkFactory;
import com.powsybl.iidm.network.VariantManager;
import com.powsybl.iidm.serde.NetworkSerDe;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * @author Florentine Rosiere {@literal <florentine.rosiere at rte-france.com>}
 */
public final class NetworkCopyUtils {

    private NetworkCopyUtils() {
    }

    /**
     * Deep copy of the network working variant.
     * {@link NetworkSerDe#copy(Network)} serializes the network in another thread: when variant multi-thread access is allowed,
     * the working variant has to be set in this thread too.
     */
    public static Network copy(Network network) {
        VariantManager variantManager = network.getVariantManager();
        if (!variantManager.isVariantMultiThreadAccessAllowed()) {
            return NetworkSerDe.copy(network);
        }
        String workingVariantId = variantManager.getWorkingVariantId();
        ExecutorService executor = Executors.newSingleThreadExecutor(runnable -> new Thread(() -> {
            variantManager.setWorkingVariant(workingVariantId);
            runnable.run();
        }, "network-copy"));
        try {
            return NetworkSerDe.copy(network, NetworkFactory.findDefault(), executor);
        } finally {
            executor.shutdown();
        }
    }
}
