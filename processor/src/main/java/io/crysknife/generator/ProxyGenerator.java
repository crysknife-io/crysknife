/*
 * Copyright © 2021 Treblereel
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


package io.crysknife.generator;

import io.crysknife.annotation.CircularDependency;
import io.crysknife.definition.BeanDefinition;
import io.crysknife.generator.api.ClassMetaInfo;
import io.crysknife.generator.api.Generator;
import io.crysknife.generator.api.IOCGenerator;
import io.crysknife.generator.api.WiringElementType;
import io.crysknife.generator.context.IOCContext;
import io.crysknife.logger.TreeLogger;

/**
 * Generates the {@code Proxy<Bean>} of a {@code @CircularDependency} bean with the target
 * platform's {@link io.crysknife.platform.AbstractProxyWriter}.
 *
 * @author Dmitrii Tikhomirov Created by treblereel 9/30/21
 */
@Generator
public class ProxyGenerator extends IOCGenerator<BeanDefinition> {

    public ProxyGenerator(TreeLogger treeLogger, IOCContext iocContext) {
        super(treeLogger, iocContext);
    }

    @Override
    public void register() {
        iocContext.register(CircularDependency.class, WiringElementType.CLASS_DECORATOR, this);
    }

    @Override
    public void generate(ClassMetaInfo classMetaInfo, BeanDefinition beanDefinition) {
        iocContext.getGenerationContext().getPlatform().proxyWriter(iocContext)
                .write(classMetaInfo, beanDefinition);
    }
}
