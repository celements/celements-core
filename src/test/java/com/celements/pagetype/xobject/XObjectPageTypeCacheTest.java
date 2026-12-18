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
package com.celements.pagetype.xobject;

import static com.celements.common.test.CelementsTestUtils.*;
import static org.easymock.EasyMock.*;
import static org.junit.Assert.*;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.junit.Before;
import org.junit.Test;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.observation.EventListener;

import com.celements.common.test.AbstractComponentTest;
import com.celements.model.access.IModelAccessFacade;
import com.celements.model.util.ModelUtils;
import com.celements.pagetype.PageTypeReference;
import com.celements.pagetype.classes.PageTypePropertiesClass;
import com.celements.pagetype.cmd.GetPageTypesCommand;
import com.celements.pagetype.xobject.event.XObjectPageTypeUpdatedEvent;
import com.xpn.xwiki.XWiki;
import com.xpn.xwiki.XWikiContext;
import com.xpn.xwiki.doc.CelDocument;
import com.xpn.xwiki.doc.XWikiDocument;
import com.xpn.xwiki.objects.BaseObject;
import com.xpn.xwiki.web.Utils;

public class XObjectPageTypeCacheTest extends AbstractComponentTest {

  private IModelAccessFacade modelAccess;

  private XWikiContext context;
  private XWiki xwiki;
  private GetPageTypesCommand getPageTypeCmdMock;
  private XObjectPageTypeCache xObjPageTypeCache;
  private WikiReference wikiRef;

  @Before
  public void setUp_XObjectPageTypeCacheTest() throws Exception {
    modelAccess = registerComponentMock(IModelAccessFacade.class);
    context = getContext();
    xwiki = getWikiMock();
    xObjPageTypeCache = (XObjectPageTypeCache) Utils.getComponent(IXObjectPageTypeCacheRole.class);
    getPageTypeCmdMock = createDefaultMock(GetPageTypesCommand.class);
    xObjPageTypeCache.injectedTest_getPageTypeCmd = getPageTypeCmdMock;
    wikiRef = new WikiReference(context.getDatabase());
  }

  @Test
  public void testInvalidateCacheForWiki_celements2web() {
    assertNotNull(xObjPageTypeCache.getPageTypeRefCache());
    replayDefault();
    xObjPageTypeCache.invalidateCacheForWiki(new WikiReference("celements2web"));
    assertTrue(xObjPageTypeCache.getPageTypeRefCache().isEmpty());
    verifyDefault();
  }

  @Test
  public void testInvalidateCacheForWiki() {
    Map<WikiReference, List<PageTypeReference>> pageTypeRefCache = xObjPageTypeCache.getPageTypeRefCache();
    assertNotNull(pageTypeRefCache);
    PageTypeReference pageTypeRefMack = createDefaultMock(PageTypeReference.class);
    pageTypeRefCache.put(wikiRef, Arrays.asList(pageTypeRefMack));
    assertTrue(pageTypeRefCache.containsKey(wikiRef));
    replayDefault();
    xObjPageTypeCache.invalidateCacheForWiki(wikiRef);
    assertNotNull(xObjPageTypeCache.getPageTypeRefCache());
    assertFalse(pageTypeRefCache.containsKey(wikiRef));
    verifyDefault();
  }

  @Test
  public void testGetPageTypesRefsForWiki() throws Exception {
    Set<String> allPageTypeNames = new HashSet<>(Arrays.asList("PageTypes.RichText"));
    expect(getPageTypeCmdMock.getAllXObjectPageTypes(same(context))).andReturn(allPageTypeNames);
    expect(modelAccess.getCelDocument(reference("PageTypes.RichText")))
        .andReturn(Optional.empty()).anyTimes();
    DocumentReference centralRichTextPTdocRef = new DocumentReference("celements2web", "PageTypes",
        "RichText");
    XWikiDocument centralRichTextPTdoc = new XWikiDocument(centralRichTextPTdocRef);
    expect(modelAccess.getCelDocument(reference("celements2web:PageTypes.RichText")))
        .andReturn(Optional.of(CelDocument.from(centralRichTextPTdoc))).anyTimes();
    replayDefault();
    List<PageTypeReference> allPageTypes = xObjPageTypeCache.getPageTypesRefsForWiki(wikiRef);
    assertFalse("expecting RichtText page type reference.", allPageTypes.isEmpty());
    PageTypeReference richTextPTref = allPageTypes.get(0);
    assertEquals("RichText", richTextPTref.getConfigName());
    assertEquals(Arrays.asList(""), richTextPTref.getCategories());
    try {
      allPageTypes.remove(0);
      fail("should throw UnsupportedOperationException");
    } catch (UnsupportedOperationException exc) {
      // expected
    }
    verifyDefault();
  }

  @Test
  public void test_updateRefreshesOnlyTheAffectedWiki() {
    var reference = reference("PageTypes.RichText");
    var original = definitionWithCategory(reference, "original");
    var updated = definitionWithCategory(reference, "updated");
    var otherWiki = new WikiReference("otherwiki");
    var otherRefs = List.of(new PageTypeReference("RichText",
        XObjectPageTypeProvider.X_OBJECT_PAGE_TYPE_PROVIDER, List.of("other")));
    xObjPageTypeCache.getPageTypeRefCache().put(otherWiki, otherRefs);
    var listener = getBeanFactory().getBean("XObjectPageTypeCacheListener", EventListener.class);
    expect(getPageTypeCmdMock.getAllXObjectPageTypes(same(context)))
        .andReturn(Set.of("PageTypes.RichText")).times(2);
    expect(modelAccess.getCelDocument(reference)).andReturn(Optional.of(CelDocument.from(original)))
        .andReturn(Optional.of(CelDocument.from(updated)));

    replayDefault();
    assertEquals(List.of("original"),
        xObjPageTypeCache.getPageTypesRefsForWiki(wikiRef).get(0).getCategories());
    listener.onEvent(new XObjectPageTypeUpdatedEvent(reference), updated, context);
    assertEquals(List.of("updated"),
        xObjPageTypeCache.getPageTypesRefsForWiki(wikiRef).get(0).getCategories());
    assertSame(otherRefs, xObjPageTypeCache.getPageTypesRefsForWiki(otherWiki));
    verifyDefault();
  }

  private XWikiDocument definitionWithCategory(DocumentReference reference, String category) {
    var document = new XWikiDocument(reference);
    var properties = new BaseObject();
    properties.setXClassReference(PageTypePropertiesClass.CLASS_REF.getDocRef(wikiRef));
    properties.setStringValue("category", category);
    document.addXObject(properties);
    return document;
  }

  private DocumentReference reference(String name) {
    return getBeanFactory().getBean(ModelUtils.class).resolveRef(name, DocumentReference.class,
        context.getWikiRef());
  }
}
