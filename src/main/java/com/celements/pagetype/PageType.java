/*
 * See the NOTICE file distributed with this work for additional
 * information regarding copyright ownership.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package com.celements.pagetype;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import org.xwiki.model.EntityType;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.DocumentReferenceResolver;
import org.xwiki.model.reference.EntityReferenceResolver;

import com.celements.model.access.IModelAccessFacade;
import com.celements.model.access.exception.DocumentLoadException;
import com.celements.model.classes.fields.ClassField;
import com.celements.model.classes.fields.PlainClassField;
import com.celements.model.object.ObjectFetcher.FieldView;
import com.celements.model.object.xwiki.XWikiObjectFetcher;
import com.celements.model.reference.RefBuilder;
import com.celements.model.util.ModelUtils;
import com.celements.pagetype.classes.PageTypePropertiesClass;
import com.xpn.xwiki.XWikiConstant;
import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;
import com.xpn.xwiki.web.Utils;

/**
 * TODO merge/move with/to XObjectPageTypeConfig or PageTypeService
 */
public class PageType {

  private static final String CENTRAL_PREFIX = XWikiConstant.CENTRAL_WIKI.getName() + ":";
  private static final ClassField<Object> TITLE_FLAG = new PlainClassField<>(
      PageTypePropertiesClass.CLASS_REF,
      PageTypePropertiesClass.PAGETYPE_PROP_HASPAGETITLE.getName(), Object.class);
  private static final ClassField<Object> FRAME_FLAG = new PlainClassField<>(
      PageTypePropertiesClass.CLASS_REF, PageTypePropertiesClass.PAGETYPE_PROP_SHOW_FRAME.getName(),
      Object.class);

  /**
   * @deprecated since 2.18.0 instead use PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS
   */
  @Deprecated
  public static final String PAGE_TYPE_PROPERTIES = PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS;

  /**
   * @deprecated since 2.29.1 instead use pageTypeDocRef
   */
  @Deprecated
  private String pageTypeFN;

  private DocumentReference pageTypeDocRef;

  /**
   * @deprecated since 2.29.1 instead use PageType(DocumentReference)
   */
  @Deprecated
  public PageType(String pageTypeFN) {
    this.pageTypeFN = pageTypeFN;
    this.pageTypeDocRef = getModelUtils().resolveRef(pageTypeFN, DocumentReference.class);
  }

  public PageType(DocumentReference pageTypeDocRef) {
    this.pageTypeDocRef = pageTypeDocRef;
    this.pageTypeFN = getModelUtils().serializeRefLocal(pageTypeDocRef);
  }

  public String getConfigName(XWikiContext context) {
    DocumentReference pageTypeDocRef = getModelUtils().resolveRef(getFullName(),
        DocumentReference.class);
    return pageTypeDocRef.getName();
  }

  public XWikiDocument getTemplateDocument(XWikiContext context) throws XWikiException {
    var reference = resolveDocument(pageTypeFN, context);
    var modelAccess = getModelAccess();
    try {
      return modelAccess.getDocumentOpt(reference).orElseGet(() -> modelAccess.getOrCreateDocument(
          hasExplicitWiki() ? reference : centralReference(reference)));
    } catch (DocumentLoadException exc) {
      if (exc.getCause() instanceof XWikiException cause) {
        throw cause;
      }
      throw new XWikiException(XWikiException.MODULE_XWIKI_STORE,
          XWikiException.ERROR_XWIKI_STORE_HIBERNATE_READING_DOC, exc.getMessage(), exc);
    }
  }

  /**
   * @deprecated since 2.29.1 instead use DocumentReference getDocumentReference()
   */
  @Deprecated
  public String getFullName() {
    return pageTypeFN;
  }

  public DocumentReference getDocumentReference() {
    return pageTypeDocRef;
  }

  public BaseObject getPageTypeProperties(XWikiContext context) {
    return findFirstProperties(context).orElse(null);
  }

  private Optional<BaseObject> findFirstProperties(XWikiContext context) {
    return findProperties(context, XWikiObjectFetcher::findFirst);
  }

  private <T> Optional<T> findProperties(XWikiContext context,
      Function<XWikiObjectFetcher, Optional<T>> select) {
    var reference = resolveDocument(pageTypeFN, context);
    try {
      var local = fetchProperties(reference).flatMap(select);
      if (local.isPresent() || XWikiConstant.CENTRAL_WIKI.equals(reference.getWikiReference())
          || hasExplicitWiki()) {
        return local;
      }
      return fetchProperties(centralReference(reference)).flatMap(select);
    } catch (DocumentLoadException exc) {
      return Optional.empty();
    }
  }

  private Optional<XWikiObjectFetcher> fetchProperties(DocumentReference reference) {
    return getModelAccess().getDocumentOpt(reference)
        .map(doc -> XWikiObjectFetcher.on(doc).filter(PageTypePropertiesClass.CLASS_REF));
  }

  private Optional<FieldView> findPropertyFields(XWikiContext context) {
    return findProperties(context, fetcher -> fetcher.streamFields().findFirst());
  }

  private DocumentReference resolveDocument(String name, XWikiContext context) {
    return getModelUtils().resolveRef(name, DocumentReference.class, context.getWikiRef());
  }

  private static DocumentReference centralReference(DocumentReference reference) {
    return RefBuilder.from(reference).wiki(XWikiConstant.CENTRAL_WIKI.getName())
        .build(DocumentReference.class);
  }

  private boolean hasExplicitWiki() {
    @SuppressWarnings("unchecked")
    EntityReferenceResolver<String> resolver = Utils.getComponent(EntityReferenceResolver.class,
        "relative");
    return resolver.resolve(pageTypeFN, EntityType.DOCUMENT).extractReference(EntityType.WIKI)
        != null;
  }

  public boolean hasPageTitle(XWikiContext context) {
    return findPropertyFields(context).map(fields -> numericFlag(fields, TITLE_FLAG) == 1)
        .orElse(false);
  }

  public boolean showFrame(XWikiContext context) {
    return "login".equals(context.getAction()) || findPropertyFields(context)
        .map(fields -> numericFlag(fields, FRAME_FLAG) != 0).orElse(true);
  }

  private static int numericFlag(FieldView fields, ClassField<Object> field) {
    return fields.get(field).filter(Number.class::isInstance)
        .map(Number.class::cast).map(Number::intValue).orElse(0);
  }

  public List<String> getCategories(XWikiContext context) {
    String category = getCategoryString(context);
    return category.isEmpty() ? Collections.emptyList() : Arrays.asList(category.split(","));
  }

  public String getCategoryString(XWikiContext context) {
    return readStringProperty(context, PageTypePropertiesClass.PAGETYPE_PROP_CATEGORY.getName())
        .orElse("");
  }

  public String getRenderTemplate(String renderMode, XWikiContext context) throws XWikiException {
    return getRenderTemplateForRenderMode(renderMode, context);
  }

  String getRenderTemplateForRenderMode(String renderMode, XWikiContext context)
      throws XWikiException {
    return readStringProperty(context, "page_" + renderMode)
        .map(template -> resolveTemplatePath(template, context)).orElse(null);
  }

  public String resolveTemplatePath(String specView, XWikiContext context) {
    if (specView != null && !specView.trim().isEmpty() && !templateExists(specView)) {
      if (!specView.startsWith(CENTRAL_PREFIX) && templateExists(CENTRAL_PREFIX + specView)) {
        return CENTRAL_PREFIX + specView;
      }
      return ":" + specView.replace(CENTRAL_PREFIX, "");
    }
    return specView;
  }

  private boolean templateExists(String name) {
    @SuppressWarnings("unchecked")
    DocumentReferenceResolver<String> resolver = Utils.getComponent(DocumentReferenceResolver.class,
        "currentmixed");
    try {
      return getModelAccess().exists(resolver.resolve(name));
    } catch (DocumentLoadException exc) {
      return false;
    }
  }

  public String getPrettyName(XWikiContext context) {
    return readStringProperty(context, PageTypePropertiesClass.PAGETYPE_PROP_TYPE_NAME.getName())
        .orElse("");
  }

  private Optional<String> readStringProperty(XWikiContext context, String name) {
    // The fetcher's field view trims strings, but legacy values can contain significant spaces.
    return findFirstProperties(context).map(properties -> properties.getStringValue(name));
  }

  private IModelAccessFacade getModelAccess() {
    return Utils.getComponent(IModelAccessFacade.class);
  }

  ModelUtils getModelUtils() {
    return Utils.getComponent(ModelUtils.class);
  }

}
