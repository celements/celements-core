package com.celements.navigation.factories;

import javax.inject.Inject;
import javax.inject.Named;
import javax.validation.constraints.NotNull;

import org.springframework.context.annotation.Lazy;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.xwiki.context.Execution;
import org.xwiki.model.reference.DocumentReference;

import com.celements.navigation.NavigationConfig;
import com.celements.pagetype.PageTypeReference;
import com.celements.pagetype.service.IPageTypeResolverRole;
import com.xpn.xwiki.XWikiContext;

@Lazy
@Primary
@Service(DefaultNavigationFactory.NAME)
public class DefaultNavigationFactory extends AbstractNavigationFactory<DocumentReference> {

  public static final String NAME = "defaultNavigationFactory";

  @Inject
  @Named(XObjectNavigationFactory.XOBJECT_NAV_FACTORY_HINT)
  private NavigationFactory<DocumentReference> xobjNavFactory;

  @Inject
  @Named(PageTypeNavigationFactory.PAGETYPE_NAV_FACTORY_HINT)
  private NavigationFactory<DocumentReference> pageTypeNavFactory;

  @Inject
  @Named(JavaNavigationFactory.JAVA_NAV_FACTORY_HINT)
  private NavigationFactory<PageTypeReference> javaNavFactory;

  @Inject
  private IPageTypeResolverRole pageTypeResolver;

  @Inject
  private Execution execution;

  private XWikiContext getContext() {
    return (XWikiContext) execution.getContext().getProperty("xwikicontext");
  }

  @Override
  @NotNull
  protected DocumentReference getDefaultConfigReference() {
    return getContext().getDoc().getDocumentReference();
  }

  private PageTypeReference getJavaConfigReference(DocumentReference configReference) {
    PageTypeReference pageTypeRef;
    if (getDefaultConfigReference().equals(configReference)) {
      pageTypeRef = pageTypeResolver.resolvePageTypeRefForCurrentDoc();
    } else {
      pageTypeRef = pageTypeResolver.resolvePageTypeReferenceWithDefault(configReference);
    }
    return pageTypeRef;
  }

  @Override
  @NotNull
  public NavigationConfig getNavigationConfig(DocumentReference configReference) {
    NavigationConfig theNavConfig = NavigationConfig.DEFAULTS;
    PageTypeReference javaConfigReference = getJavaConfigReference(configReference);
    if (javaNavFactory.hasNavigationConfig(javaConfigReference)) {
      theNavConfig = theNavConfig.overlay(javaNavFactory.getNavigationConfig(javaConfigReference));
    }
    if (pageTypeNavFactory.hasNavigationConfig(configReference)) {
      theNavConfig = theNavConfig.overlay(pageTypeNavFactory.getNavigationConfig(configReference));
    }
    if (xobjNavFactory.hasNavigationConfig(configReference)) {
      theNavConfig = theNavConfig.overlay(xobjNavFactory.getNavigationConfig(configReference));
    }
    return theNavConfig;
  }

  @Override
  public boolean hasNavigationConfig(DocumentReference configReference) {
    PageTypeReference javaConfigReference = getJavaConfigReference(configReference);
    return (javaNavFactory.hasNavigationConfig(javaConfigReference)
        || pageTypeNavFactory.hasNavigationConfig(configReference)
        || xobjNavFactory.hasNavigationConfig(configReference));
  }

}
