/*
 * Copyright © 2020 Treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except
 * in compliance with the License. You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software distributed under the License
 * is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express
 * or implied. See the License for the specific language governing permissions and limitations under
 * the License.
 */

package io.crysknife.ui.navigation.generator;

import java.util.Set;

import jakarta.enterprise.context.ApplicationScoped;
import javax.lang.model.element.TypeElement;

import io.crysknife.generator.ManagedBeanGenerator;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;
import io.crysknife.ui.navigation.client.annotation.Page;
import io.crysknife.ui.navigation.client.internal.NavigationGraph;

/**
 * @author Dmitrii Tikhomirov Created by treblereel 3/1/20
 */
@Generator(platforms = {"j2cl", "jre", "gwt2"})
public class NavigationGenerator extends ManagedBeanGenerator {

    public NavigationGenerator(TreeLogger treeLogger, IOCContext iocContext) {
        super(treeLogger, iocContext);
    }

    @Override
    public void register() {
        iocContext.register(ApplicationScoped.class, NavigationGraph.class, WiringElementType.BEAN,
                this);
        // the lifecycle methods of a page may be private
        iocContext.registerAnnotationOfPrivateMethods(
                io.crysknife.ui.navigation.client.annotation.PageShowing.class);
        iocContext.registerAnnotationOfPrivateMethods(
                io.crysknife.ui.navigation.client.annotation.PageShown.class);
        iocContext.registerAnnotationOfPrivateMethods(
                io.crysknife.ui.navigation.client.annotation.PageUpdate.class);
        iocContext.registerAnnotationOfPrivateMethods(
                io.crysknife.ui.navigation.client.annotation.PageHiding.class);
        iocContext.registerAnnotationOfPrivateMethods(
                io.crysknife.ui.navigation.client.annotation.PageHidden.class);
    }

    @Override
    public void before() {
        Set<TypeElement> pages = iocContext.getTypeElementsByAnnotation(Page.class.getCanonicalName());
        if (!pages.isEmpty()) {
            new NavigationGraphGenerator(iocContext, pages)
                    .generate(logger.branch(TreeLogger.DEBUG, " starting generating navigation"));
        }
    }

}
