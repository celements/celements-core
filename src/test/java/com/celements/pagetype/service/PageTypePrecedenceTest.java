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
package com.celements.pagetype.service;

import static com.celements.common.test.CelementsTestUtils.*;
import static org.easymock.EasyMock.*;
import static org.junit.Assert.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.Before;
import org.junit.Test;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.script.service.ScriptService;

import com.celements.common.test.AbstractComponentTest;
import com.celements.model.access.IModelAccessFacade;
import com.celements.pagetype.IPageTypeConfig;
import com.celements.pagetype.PageTypeClasses;
import com.celements.pagetype.java.JavaPageTypeProvider;
import com.celements.pagetype.xobject.XObjectPageTypeProvider;
import com.xpn.xwiki.doc.CelDocument;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;
import com.xpn.xwiki.store.XWikiStoreInterface;

public class PageTypePrecedenceTest extends AbstractComponentTest {

  private static final String DB_PROVIDER = XObjectPageTypeProvider.X_OBJECT_PAGE_TYPE_PROVIDER;
  private static final String JAVA_PROVIDER = JavaPageTypeProvider.PROVIDER_HINT;
  private static final String RICH_TEXT = "RichText";
  private static final String PAGE = "PageTypes.RichText";
  private static final String CENTRAL = "celements2web";
  private final Map<String, XWikiDocument> definitions = new LinkedHashMap<>();
  private PageTypeScriptService scriptService;

  @Before
  public void prepareTest() throws Exception {
    var modelAccess = registerComponentMock(IModelAccessFacade.class);
    scriptService = (PageTypeScriptService) getBeanFactory().getBean("pageType", ScriptService.class);
    var store = createDefaultMock(XWikiStoreInterface.class);
    expect(getWikiMock().getStore()).andReturn(store).anyTimes();
    expect(store.existsWiki(anyObject(WikiReference.class))).andReturn(true).anyTimes();
    expect(getWikiMock().<String>search(anyString(), same(getContext()))).andAnswer(() -> {
      var doc = definitions.get(getContext().getDatabase());
      return doc != null && doc.getObject(PageTypeClasses.PAGE_TYPE_PROPERTIES_CLASS) != null
          ? List.of(PAGE) : List.of();
    }).anyTimes();
    expect(modelAccess.exists(anyObject(DocumentReference.class))).andReturn(true).anyTimes();
    expect(modelAccess.getCelDocument(anyObject(DocumentReference.class))).andAnswer(() -> {
      DocumentReference reference = getCurrentArgument(0);
      assertEquals(RICH_TEXT, reference.getName());
      return Optional.ofNullable(definitions.get(reference.getWikiReference().getName()))
          .map(CelDocument::from);
    }).anyTimes();
  }

  @Test
  public void test_scriptServiceUsesTheWinningDefinitionPerWiki() {
    definitions.put(CENTRAL, document(CENTRAL, 1, "central"));
    definitions.put("localtrue", document("localtrue", 1, "local"));
    definitions.put("localfalse", document("localfalse", 0, "local"));
    definitions.put("placeholder", document("placeholder", null, null));
    replayDefault();
    assertWinner("localtrue", true, "local");
    assertWinner("nolocal", true, "central");
    assertWinner("placeholder", true, "central");
    assertWinner("localfalse", false, "local");
    assertWinner("localtrue", true, "local");
    definitions.remove(CENTRAL);
    definitions.put("javaonly", document("javaonly", null, null));
    getContext().setDatabase("javaonly");
    assertFalse(scriptService.getPageTypeConfig(RICH_TEXT).hasPageTitle());
    assertEquals(JAVA_PROVIDER, getBeanFactory().getBean(PageTypeService.class)
        .getPageTypeReference(RICH_TEXT).get().getProviderHint());
    assertTrue(scriptService.getPageTypesByCategories(List.of("pageType"), false).contains(RICH_TEXT));
    assertTrue(scriptService.getPageTypeConfig(RICH_TEXT).getCategories().contains("pageType"));
    verifyDefault();
  }

  private void assertWinner(String wiki, boolean title, String category) {
    getContext().setDatabase(wiki);
    IPageTypeConfig config = scriptService.getPageTypeConfig(RICH_TEXT);
    assertEquals(title, config.hasPageTitle());
    assertEquals(List.of(category), config.getCategories());
    assertEquals("Templates." + category, config.getRenderTemplateForRenderMode("view"));
    var refs = scriptService.getPageTypeRefsForCategories(List.of(category), false);
    assertEquals(1, refs.size());
    assertEquals(RICH_TEXT, refs.get(0).getConfigName());
    assertEquals(DB_PROVIDER, refs.get(0).getProviderHint());
    assertFalse(scriptService.getPageTypesByCategories(List.of("pageType"), false).contains(RICH_TEXT));
    assertFalse(scriptService.getPageTypesByCategories(
        List.of(category.equals("local") ? "central" : "local"), false).contains(RICH_TEXT));
  }

  private XWikiDocument document(String wiki, Integer title, String category) {
    var doc = new XWikiDocument(new DocumentReference(wiki, "PageTypes", RICH_TEXT));
    if (category != null) {
      var properties = new BaseObject();
      properties.setXClassReference(new DocumentReference(wiki, "Celements2", "PageTypeProperties"));
      properties.setStringValue("category", category);
      properties.setStringValue("page_view", "Templates." + category);
      if (title != null) {
        properties.setIntValue("haspagetitle", title);
      }
      doc.addXObject(properties);
    }
    return doc;
  }
}
