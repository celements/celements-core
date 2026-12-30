package com.celements.navigation.factories;

import javax.inject.Inject;
import javax.inject.Named;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;
import org.xwiki.component.descriptor.ComponentRole;
import org.xwiki.context.Execution;
import org.xwiki.model.reference.DocumentReference;

import com.celements.navigation.NavigationConfig;
import com.celements.pagetype.PageTypeReference;
import com.celements.pagetype.service.IPageTypeResolverRole;
import com.celements.pagetype.xobject.XObjectPageTypeUtilsRole;
import com.xpn.xwiki.XWikiContext;

@Lazy
// The pageType script service uses the same hint under a different role.
@Service("com.celements.navigation.factories.NavigationFactory" + ComponentRole.BEAN_NAME_SEPARATOR
    + PageTypeNavigationFactory.PAGETYPE_NAV_FACTORY_HINT)
public class PageTypeNavigationFactory extends AbstractNavigationFactory<DocumentReference> {

  public static final String PAGETYPE_NAV_FACTORY_HINT = "pageType";

  @Inject
  @Named(XObjectNavigationFactory.XOBJECT_NAV_FACTORY_HINT)
  private NavigationFactory<DocumentReference> xobjNavFactory;

  @Inject
  private IPageTypeResolverRole pageTypeResolver;

  @Inject
  private XObjectPageTypeUtilsRole xobjPageTypeUtils;

  @Inject
  private Execution execution;

  XWikiContext getContext() {
    return (XWikiContext) execution.getContext().getProperty("xwikicontext");
  }

  @Override
  protected DocumentReference getDefaultConfigReference() {
    return getContext().getDoc().getDocumentReference();
  }

  @Override
  public NavigationConfig getNavigationConfig(DocumentReference docRef) {
    DocumentReference pageTypeDocRef = getPageTypeDocRef(docRef);
    return xobjNavFactory.getNavigationConfig(pageTypeDocRef);
  }

  @Override
  public boolean hasNavigationConfig(DocumentReference docRef) {
    DocumentReference pageTypeDocRef = getPageTypeDocRef(docRef);
    return xobjNavFactory.hasNavigationConfig(pageTypeDocRef);
  }

  private DocumentReference getPageTypeDocRef(DocumentReference configReference) {
    PageTypeReference pageTypeRef = getPageTypeRefForConfigReference(configReference);
    return xobjPageTypeUtils.getDocRefForPageType(pageTypeRef);
  }

  private PageTypeReference getPageTypeRefForConfigReference(DocumentReference configReference) {
    if (getDefaultConfigReference().equals(configReference)) {
      return pageTypeResolver.resolvePageTypeRefForCurrentDoc();
    } else {
      return pageTypeResolver.resolvePageTypeReferenceWithDefault(configReference);
    }
  }

}
