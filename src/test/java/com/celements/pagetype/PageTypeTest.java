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

import static com.celements.common.test.CelementsTestUtils.*;
import static junit.framework.Assert.*;
import static org.easymock.EasyMock.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.xwiki.model.reference.DocumentReference;

import com.celements.common.test.AbstractComponentTest;
import com.celements.model.access.IModelAccessFacade;
import com.celements.model.access.exception.DocumentLoadException;
import com.celements.model.util.ModelUtils;
import com.celements.pagetype.cmd.PageTypeCommand;
import com.xpn.xwiki.XWiki;
import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.XWikiException;
import com.xpn.xwiki.doc.CelDocument;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;
import com.xpn.xwiki.web.XWikiRequest;

public class PageTypeTest extends AbstractComponentTest {

  private IModelAccessFacade modelAccess;

  private static final String TEST_PAGE_TYPE_DOC = "TestPageType";
  private static final String TEST_PAGE_TYPE_SPACE = "PageTypes";
  private static final String TEST_PAGE_TYPE_FN = TEST_PAGE_TYPE_SPACE + "." + TEST_PAGE_TYPE_DOC;

  private XWikiContext context;
  private XWiki mockWiki;
  private XWikiRequest request;
  private PageType pageType;
  private DocumentReference testPageTypeDocRef;

  @Before
  public void setUp_PageTypeTest() throws Exception {
    modelAccess = registerComponentMock(IModelAccessFacade.class);
    context = getContext();
    mockWiki = createMock(XWiki.class);
    context.setWiki(mockWiki);
    request = createMock(XWikiRequest.class);
    context.setRequest(request);
    testPageTypeDocRef = new DocumentReference(context.getDatabase(), TEST_PAGE_TYPE_SPACE,
        TEST_PAGE_TYPE_DOC);
    pageType = new PageType(testPageTypeDocRef);
  }

  @Test
  @Deprecated
  public void testDeprecatedConstructor() {
    PageType testPageType = new PageType(TEST_PAGE_TYPE_FN);
    replayAll();
    assertEquals(TEST_PAGE_TYPE_FN, testPageType.getFullName());
    assertEquals(testPageTypeDocRef, testPageType.getDocumentReference());
    verifyAll();
  }

  @Test
  @Deprecated
  public void testGetFullName() {
    replayAll();
    assertEquals(TEST_PAGE_TYPE_FN, pageType.getFullName());
    verifyAll();
  }

  @Test
  public void testGetDocumentReference() {
    replayAll();
    assertEquals(testPageTypeDocRef, pageType.getDocumentReference());
    verifyAll();
  }

  @Test
  public void testGetTemplateDocument_localPlaceholder() throws XWikiException {
    XWikiDocument localDoc = new XWikiDocument(testPageTypeDocRef);

    expect(modelAccess.getDocumentOpt(reference(TEST_PAGE_TYPE_FN)))
        .andReturn(Optional.of(localDoc));
    replayAll();
    assertSame(localDoc, pageType.getTemplateDocument(context));
    verifyAll();
  }

  @Test
  public void testGetPageTypeProperties_qualifiedPlaceholder() throws XWikiException {
    String qualifiedName = "otherwiki:" + TEST_PAGE_TYPE_FN;
    PageType qualifiedPageType = new PageType(qualifiedName);
    XWikiDocument doc = new XWikiDocument(new DocumentReference("otherwiki", TEST_PAGE_TYPE_SPACE,
        TEST_PAGE_TYPE_DOC));
    expect(modelAccess.getCelDocument(reference(qualifiedName)))
        .andAnswer(() -> Optional.of(CelDocument.from(doc)));
    replayAll();
    assertNull(qualifiedPageType.getPageTypeProperties(context));
    verifyAll();
  }

  @Test
  public void testGetPageTypeProperties_colonInLocalName() throws XWikiException {
    String localName = "PageTypes.Article:Detail";
    PageType localPageType = new PageType(localName);
    expect(modelAccess.getCelDocument(reference(localName))).andReturn(Optional.empty());
    XWikiDocument centralDoc = new XWikiDocument(new DocumentReference("celements2web", "PageTypes",
        "Article:Detail"));
    BaseObject properties = new BaseObject();
    properties.setXClassReference(getPTPropClassRef("celements2web"));
    centralDoc.addXObject(properties);
    expect(modelAccess.getCelDocument(reference("celements2web:" + localName)))
        .andAnswer(() -> Optional.of(CelDocument.from(centralDoc)));
    replayAll();
    assertEquals(properties.getXClassReference(),
        localPageType.getPageTypeProperties(context).getXClassReference());
    verifyAll();
  }

  @Test
  public void testShowFrame_missing_properties() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    XWikiDocument templateDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(templateDoc))).anyTimes();
    expect(modelAccess.getCelDocument(reference("celements2web:" + TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(new XWikiDocument()))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    boolean showFrame = pageType.showFrame(context);
    assertTrue("default value of showFrame must be true.", showFrame);
    verifyAll();
  }

  @Test
  public void testGetRenderTemplateForRenderMode_missing_properties() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    XWikiDocument templateDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(templateDoc))).anyTimes();
    expect(modelAccess.getCelDocument(reference("celements2web:" + TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(new XWikiDocument()))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    String templName = pageType.getRenderTemplateForRenderMode("view", context);
    assertNull("default value of renderTemplate must be null.", templName);
    verifyAll();
  }

  @Test
  public void testGetRenderTemplateForRenderMode_localTemplate() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    String ptName = TEST_PAGE_TYPE_FN;

    XWikiDocument pageTypeDoc = new XWikiDocument();
    BaseObject ptPropertiesObj = new BaseObject();
    ptPropertiesObj.setClassName(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS);
    String ptViewTemplate = "Templates.TestPageView";
    ptPropertiesObj.setStringValue("page_view", ptViewTemplate);
    pageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, ptPropertiesObj);
    expect(modelAccess.getCelDocument(reference(ptName)))
        .andAnswer(() -> Optional.of(CelDocument.from(pageTypeDoc))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(modelAccess.exists(reference(ptViewTemplate))).andReturn(true).anyTimes();
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    String templName = pageType.getRenderTemplateForRenderMode("view", context);
    assertNotNull("if local template exists renderTemplate must NOT return null.", templName);
    assertEquals(ptViewTemplate, templName);
    verifyAll();
  }

  @Test
  public void testGetRenderTemplateForRenderMode_celements2webTemplate() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    String ptName = TEST_PAGE_TYPE_FN;

    XWikiDocument pageTypeDoc = new XWikiDocument();
    BaseObject ptPropertiesObj = new BaseObject();
    ptPropertiesObj.setClassName(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS);
    String ptViewTemplate = "Templates.TestPageView";
    ptPropertiesObj.setStringValue("page_view", ptViewTemplate);
    pageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, ptPropertiesObj);
    expect(modelAccess.getCelDocument(reference(ptName)))
        .andAnswer(() -> Optional.of(CelDocument.from(pageTypeDoc))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(modelAccess.exists(reference(ptViewTemplate))).andReturn(false).anyTimes();
    expect(modelAccess.exists(reference("celements2web:" + ptViewTemplate)))
        .andReturn(true).anyTimes();
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    String templName = pageType.getRenderTemplateForRenderMode("view", context);
    assertNotNull("if celements2web template exists renderTemplate must NOT return null.",
        templName);
    assertEquals("celements2web:" + ptViewTemplate, templName);
    verifyAll();
  }

  @Test
  public void testGetRenderTemplateForRenderMode_diskTemplate() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    String ptName = TEST_PAGE_TYPE_FN;

    XWikiDocument pageTypeDoc = new XWikiDocument();
    BaseObject ptPropertiesObj = new BaseObject();
    ptPropertiesObj.setClassName(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS);
    String ptViewTemplate = "Templates.TestPageView";
    ptPropertiesObj.setStringValue("page_view", ptViewTemplate);
    pageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, ptPropertiesObj);
    expect(modelAccess.getCelDocument(reference(ptName)))
        .andAnswer(() -> Optional.of(CelDocument.from(pageTypeDoc))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(modelAccess.exists(reference(ptViewTemplate))).andReturn(false).anyTimes();
    expect(modelAccess.exists(reference("celements2web:" + ptViewTemplate)))
        .andReturn(false).anyTimes();
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    String templName = pageType.getRenderTemplateForRenderMode("view", context);
    assertNotNull("if disk template exists renderTemplate must NOT return null.", templName);
    assertEquals(":" + ptViewTemplate, templName);
    verifyAll();
  }

  @Test
  public void testGetRenderTemplateForRenderMode_celements2webTemplate_skipLocal()
      throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    String ptName = TEST_PAGE_TYPE_FN;

    XWikiDocument pageTypeDoc = new XWikiDocument();
    BaseObject ptPropertiesObj = new BaseObject();
    ptPropertiesObj.setClassName(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS);
    String ptViewTemplate = "celements2web:Templates.TestPageView";
    ptPropertiesObj.setStringValue("page_view", ptViewTemplate);
    pageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, ptPropertiesObj);
    expect(modelAccess.getCelDocument(reference(ptName)))
        .andAnswer(() -> Optional.of(CelDocument.from(pageTypeDoc))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(modelAccess.exists(reference(ptViewTemplate))).andReturn(true).anyTimes();
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    String templName = pageType.getRenderTemplateForRenderMode("view", context);
    assertNotNull("if celements2web template exists renderTemplate must NOT return null.",
        templName);
    assertEquals(ptViewTemplate, templName);
    verifyAll();
  }

  @Test
  public void testGetRenderTemplateForRenderMode_diskTemplate_skipLocal() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    String ptName = TEST_PAGE_TYPE_FN;

    XWikiDocument pageTypeDoc = new XWikiDocument();
    BaseObject ptPropertiesObj = new BaseObject();
    ptPropertiesObj.setClassName(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS);
    String ptViewTemplate = "celements2web:Templates.TestPageView";
    ptPropertiesObj.setStringValue("page_view", ptViewTemplate);
    pageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, ptPropertiesObj);
    expect(modelAccess.getCelDocument(reference(ptName)))
        .andAnswer(() -> Optional.of(CelDocument.from(pageTypeDoc))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(modelAccess.exists(reference(ptViewTemplate))).andReturn(false).anyTimes();
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    String templName = pageType.getRenderTemplateForRenderMode("view", context);
    assertNotNull("if disk template exists renderTemplate must NOT return null.", templName);
    assertEquals(":Templates.TestPageView", templName);
    verifyAll();
  }

  @Test
  public void testResolveTemplatePath_bareNameInCurrentSpace() {
    context.setDoc(new XWikiDocument(new DocumentReference(context.getDatabase(), "Articles",
        "Example")));
    var template = new DocumentReference(context.getDatabase(), "Articles", "ArticleView");
    expect(modelAccess.exists(template)).andReturn(true);
    replayAll();
    assertEquals("ArticleView", pageType.resolveTemplatePath("ArticleView", context));
    verifyAll();
  }

  @Test
  public void testGetRenderTemplate_preservesStoredName() throws XWikiException {
    var doc = new XWikiDocument(testPageTypeDocRef);
    var properties = new BaseObject();
    properties.setXClassReference(getPTPropClassRef(context.getDatabase()));
    properties.setStringValue("page_view", "Templates.ArticleView ");
    doc.addXObject(properties);
    var template = new DocumentReference(context.getDatabase(), "Templates", "ArticleView ");
    expect(modelAccess.getCelDocument(testPageTypeDocRef))
        .andAnswer(() -> Optional.of(CelDocument.from(doc)));
    expect(modelAccess.exists(template)).andReturn(true);
    replayAll();
    assertEquals("Templates.ArticleView ", pageType.getRenderTemplate("view", context));
    verifyAll();
  }

  @Test
  public void testResolveTemplatePath_failedLocalLookupFallsBack() {
    var local = new DocumentReference(context.getDatabase(), "Templates", "ArticleView");
    var central = new DocumentReference("celements2web", "Templates", "ArticleView");
    expect(modelAccess.exists(local)).andThrow(new DocumentLoadException(local));
    expect(modelAccess.exists(central)).andReturn(true);
    replayAll();
    assertEquals("celements2web:Templates.ArticleView",
        pageType.resolveTemplatePath("Templates.ArticleView", context));
    verifyAll();
  }

  @Test
  public void testGetCategoryString_missing_properties() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    XWikiDocument templateDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(templateDoc))).anyTimes();
    expect(modelAccess.getCelDocument(reference("celements2web:" + TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(new XWikiDocument()))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    String category = pageType.getCategoryString(context);
    assertEquals("default value of categoryString must be empty string.", "", category);
    verifyAll();
  }

  @Test
  public void testGetCategoryString() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    BaseObject pageTypeObj = new BaseObject();
    pageTypeObj.setClassName(PageTypeCommand.PAGE_TYPE_CLASSNAME);
    pageTypeObj.setStringValue("page_type", TEST_PAGE_TYPE_DOC);
    doc.setObject(PageTypeCommand.PAGE_TYPE_CLASSNAME, 0, pageTypeObj);
    XWikiDocument testPageTypeDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(testPageTypeDoc))).anyTimes();
    BaseObject paeTypePropObj = new BaseObject();
    paeTypePropObj.setXClassReference(getPTPropClassRef(context.getDatabase()));
    paeTypePropObj.setStringValue("category", "myCat");
    testPageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, paeTypePropObj);
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    assertEquals("myCat", pageType.getCategoryString(context));
    verifyAll();
  }

  @Test
  public void testGetCategories_missing_properties() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    // No PageType Object prepared -> Default PageType is RichText
    XWikiDocument templateDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(templateDoc))).anyTimes();
    expect(modelAccess.getCelDocument(reference("celements2web:" + TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(new XWikiDocument()))).anyTimes();
    // missing page_type_properties object may not lead to NPE
    // this is the tests focus.
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    assertEquals(Collections.emptyList(), pageType.getCategories(context));
    verifyAll();
  }

  @Test
  public void testGetCategories_oneCat() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    BaseObject pageTypeObj = new BaseObject();
    pageTypeObj.setClassName(PageTypeCommand.PAGE_TYPE_CLASSNAME);
    pageTypeObj.setStringValue("page_type", TEST_PAGE_TYPE_DOC);
    doc.setObject(PageTypeCommand.PAGE_TYPE_CLASSNAME, 0, pageTypeObj);
    XWikiDocument testPageTypeDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(testPageTypeDoc))).anyTimes();
    BaseObject paeTypePropObj = new BaseObject();
    paeTypePropObj.setXClassReference(getPTPropClassRef(context.getDatabase()));
    paeTypePropObj.setStringValue("category", "myCat");
    testPageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, paeTypePropObj);
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    assertEquals(Arrays.asList("myCat"), pageType.getCategories(context));
    verifyAll();
  }

  @Test
  public void testGetCategories_multipleCat() throws XWikiException {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    BaseObject pageTypeObj = new BaseObject();
    pageTypeObj.setClassName(PageTypeCommand.PAGE_TYPE_CLASSNAME);
    pageTypeObj.setStringValue("page_type", TEST_PAGE_TYPE_DOC);
    doc.setObject(PageTypeCommand.PAGE_TYPE_CLASSNAME, 0, pageTypeObj);
    XWikiDocument testPageTypeDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(testPageTypeDoc))).anyTimes();
    BaseObject paeTypePropObj = new BaseObject();
    paeTypePropObj.setXClassReference(getPTPropClassRef(context.getDatabase()));
    paeTypePropObj.setStringValue("category", "myCat,secondCat");
    testPageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, paeTypePropObj);
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    assertEquals(Arrays.asList("myCat", "secondCat"), pageType.getCategories(context));
    verifyAll();
  }

  @Test
  public void testGetPrettyName() throws Exception {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    BaseObject pageTypeObj = new BaseObject();
    pageTypeObj.setClassName(PageTypeCommand.PAGE_TYPE_CLASSNAME);
    pageTypeObj.setStringValue("page_type", TEST_PAGE_TYPE_DOC);
    doc.setObject(PageTypeCommand.PAGE_TYPE_CLASSNAME, 0, pageTypeObj);
    XWikiDocument testPageTypeDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(testPageTypeDoc))).anyTimes();
    BaseObject paeTypePropObj = new BaseObject();
    paeTypePropObj.setXClassReference(getPTPropClassRef(context.getDatabase()));
    paeTypePropObj.setStringValue("type_name", "myPrettyTypeName");
    testPageTypeDoc.setObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS, 0, paeTypePropObj);
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    assertEquals("myPrettyTypeName", pageType.getPrettyName(context));
    verifyAll();
  }

  @Test
  public void testGetPrettyName_noPropertyObj() throws Exception {
    XWikiDocument doc = new XWikiDocument();
    doc.setFullName("MySpace.MyDocument");
    BaseObject pageTypeObj = new BaseObject();
    pageTypeObj.setClassName(PageTypeCommand.PAGE_TYPE_CLASSNAME);
    pageTypeObj.setStringValue("page_type", TEST_PAGE_TYPE_DOC);
    doc.setObject(PageTypeCommand.PAGE_TYPE_CLASSNAME, 0, pageTypeObj);
    XWikiDocument testPageTypeDoc = new XWikiDocument();
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(testPageTypeDoc))).anyTimes();
    expect(modelAccess.getCelDocument(reference("celements2web:" + TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(new XWikiDocument()))).anyTimes();
    expect(request.get(eq("template"))).andReturn("").anyTimes();
    replayAll();
    assertEquals("", pageType.getPrettyName(context));
    verifyAll();
  }

  @Test
  public void testHasPageTitle_npe() throws Exception {
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN))).andReturn(Optional.empty());
    DocumentReference testPageTypeCentralDocRef = new DocumentReference("celements2web",
        TEST_PAGE_TYPE_SPACE, TEST_PAGE_TYPE_DOC);
    expect(modelAccess.getCelDocument(reference("celements2web:" + TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(new XWikiDocument(testPageTypeCentralDocRef))));
    replayAll();
    assertFalse(pageType.hasPageTitle(context));
    verifyAll();
  }

  @Test
  public void testHasPageTitle_true() throws Exception {

    DocumentReference testPageTypeDocRef = new DocumentReference(context.getDatabase(),
        TEST_PAGE_TYPE_SPACE, TEST_PAGE_TYPE_DOC);
    XWikiDocument testPTdoc = new XWikiDocument(testPageTypeDocRef);
    BaseObject ptPropObj = new BaseObject();
    ptPropObj.setXClassReference(getPTPropClassRef(context.getDatabase()));
    ptPropObj.setIntValue("haspagetitle", 1);
    testPTdoc.addXObject(ptPropObj);
    expect(modelAccess.getCelDocument(reference(TEST_PAGE_TYPE_FN)))
        .andAnswer(() -> Optional.of(CelDocument.from(testPTdoc)));
    replayAll();
    assertTrue(pageType.hasPageTitle(context));
    verifyAll();
  }

  @Test
  public void testHasPageTitle_legacyNumericProperty() {
    var doc = new XWikiDocument(testPageTypeDocRef);
    var properties = new BaseObject();
    properties.setXClassReference(getPTPropClassRef(context.getDatabase()));
    properties.setLongValue("haspagetitle", 1L);
    doc.addXObject(properties);
    expect(modelAccess.getCelDocument(testPageTypeDocRef))
        .andAnswer(() -> Optional.of(CelDocument.from(doc))).anyTimes();

    replayAll();
    assertTrue(pageType.hasPageTitle(context));
    properties.setLongValue("haspagetitle", 2L);
    assertFalse(pageType.hasPageTitle(context));
    properties.setLongValue("haspagetitle", (1L << Integer.SIZE) + 1);
    assertTrue(pageType.hasPageTitle(context));
    properties.removeField("haspagetitle");
    properties.setDoubleValue("haspagetitle", 1.5);
    assertTrue(pageType.hasPageTitle(context));
    properties.removeField("haspagetitle");
    properties.setStringValue("haspagetitle", "1");
    assertFalse(pageType.hasPageTitle(context));
    verifyAll();
  }

  @Test
  public void testShowFrame_textualFlagUsesLegacyDefault() {
    var doc = new XWikiDocument(testPageTypeDocRef);
    var properties = new BaseObject();
    properties.setXClassReference(getPTPropClassRef(context.getDatabase()));
    properties.setStringValue("show_frame", "1");
    doc.addXObject(properties);
    expect(modelAccess.getCelDocument(testPageTypeDocRef))
        .andAnswer(() -> Optional.of(CelDocument.from(doc)));
    replayAll();
    assertFalse(pageType.showFrame(context));
    verifyAll();
  }

  // *****************************************************************
  // * H E L P E R - M E T H O D S *
  // *****************************************************************/

  private DocumentReference getPTPropClassRef(String wikiName) {
    return new PageTypeClasses().getPageTypePropertiesClassRef(wikiName);
  }

  private void replayAll(Object... mocks) {
    replayDefault();
    replay(mockWiki, request);
    replay(mocks);
  }

  private void verifyAll(Object... mocks) {
    verify(mockWiki, request);
    verifyDefault();
    verify(mocks);
  }

  private DocumentReference reference(String name) {
    return getBeanFactory().getBean(ModelUtils.class).resolveRef(name, DocumentReference.class,
        context.getWikiRef());
  }
}
