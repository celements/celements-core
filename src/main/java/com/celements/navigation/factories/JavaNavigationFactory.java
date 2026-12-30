package com.celements.navigation.factories;

import java.util.List;

import javax.inject.Inject;
import javax.validation.constraints.NotNull;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import com.celements.navigation.NavigationConfig;
import com.celements.pagetype.PageTypeReference;
import com.celements.pagetype.service.IPageTypeResolverRole;

@Lazy
@Service(JavaNavigationFactory.JAVA_NAV_FACTORY_HINT)
public class JavaNavigationFactory extends AbstractNavigationFactory<PageTypeReference> {

  public static final String JAVA_NAV_FACTORY_HINT = "java";

  private static final Logger LOGGER = LoggerFactory.getLogger(JavaNavigationFactory.class);

  @Autowired(required = false)
  private List<JavaNavigationConfigurator> javaNavConfigList = List.of();

  @Inject
  private IPageTypeResolverRole pageTypeResolver;

  @Override
  protected PageTypeReference getDefaultConfigReference() {
    return pageTypeResolver.resolvePageTypeRefForCurrentDoc();
  }

  @Override
  @NotNull
  public NavigationConfig getNavigationConfig(@NotNull PageTypeReference configReference) {
    for (JavaNavigationConfigurator javaNavConfig : javaNavConfigList) {
      if (javaNavConfig.handles(configReference)) {
        LOGGER.debug("java navigation configurator for '{}' found.", configReference);
        return javaNavConfig.getNavigationConfig(configReference);
      }
    }
    LOGGER.info("java navigation configurator for '{}' NOT found.", configReference);
    return NavigationConfig.DEFAULTS;
  }

  @Override
  public boolean hasNavigationConfig(PageTypeReference configReference) {
    for (JavaNavigationConfigurator javaNavConfig : javaNavConfigList) {
      if (javaNavConfig.handles(configReference)) {
        return true;
      }
    }
    return false;
  }

}
