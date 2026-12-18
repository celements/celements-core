package com.celements.pagetype.xobject;

import static org.easymock.EasyMock.*;
import static org.junit.Assert.*;

import org.junit.Before;
import org.junit.Test;
import org.xwiki.model.reference.DocumentReference;
import org.xwiki.model.reference.WikiReference;
import org.xwiki.observation.EventListener;

import com.celements.common.test.AbstractComponentTest;
import com.celements.pagetype.xobject.event.XObjectPageTypeUpdatedEvent;
import com.celements.web.service.IWebUtilsService;
import com.xpn.xwiki.doc.XWikiDocument;

public class XObjectPageTypeCacheListenerTest extends AbstractComponentTest {

  private static final String _COMPONENT_NAME = "XObjectPageTypeCacheListener";
  private XObjectPageTypeCacheListener eventListener;

  @Before
  public void prepareTest() throws Exception {
    registerComponentMocks(IXObjectPageTypeCacheRole.class, IWebUtilsService.class);
    eventListener = getXObjectPageTypeCacheListener();
  }

  @Test
  public void testComponentSingleton() {
    assertSame(eventListener, getXObjectPageTypeCacheListener());
  }

  @Test
  public void testGetName() {
    assertEquals(_COMPONENT_NAME, eventListener.getName());
  }

  @Test
  public void test_listensForPageTypeUpdates() {
    var event = new XObjectPageTypeUpdatedEvent(
        new DocumentReference("localwiki", "PageTypes", "RichText"));
    assertTrue(eventListener.getEvents().stream()
        .anyMatch(registered -> registered.matches(event)));
  }

  @Test
  public void test_updateInvalidatesTheDocumentWiki() {
    var reference = new DocumentReference("localwiki", "PageTypes", "RichText");
    var document = new XWikiDocument(reference);
    var wiki = new WikiReference("localwiki");
    expect(getMock(IWebUtilsService.class).getWikiRef(same(document))).andReturn(wiki);
    getMock(IXObjectPageTypeCacheRole.class).invalidateCacheForWiki(wiki);

    replayDefault();
    eventListener.onEvent(new XObjectPageTypeUpdatedEvent(reference), document, getXContext());
    verifyDefault();
  }

  private XObjectPageTypeCacheListener getXObjectPageTypeCacheListener() {
    return (XObjectPageTypeCacheListener) getBeanFactory().getBean(_COMPONENT_NAME,
        EventListener.class);
  }

}
