package com.celements.navigation.listener;

import java.util.Arrays;
import java.util.List;

import javax.inject.Inject;
import javax.inject.Named;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;
import org.xwiki.component.descriptor.ComponentRole;
import org.xwiki.observation.EventListener;
import org.xwiki.observation.event.Event;

import com.celements.common.cache.IDocumentReferenceCache;
import com.celements.navigation.NavigationCache;
import com.celements.navigation.event.NavigationCreatedEvent;
import com.celements.navigation.event.NavigationDeletedEvent;
import com.celements.navigation.event.NavigationUpdatedEvent;
import com.celements.web.service.IWebUtilsService;
import com.xpn.xwiki.doc.XWikiDocument;

@Lazy
// The cache itself already owns the unqualified Spring name.
@Component("org.xwiki.observation.EventListener" + ComponentRole.BEAN_NAME_SEPARATOR
    + NavigationCache.NAME)
public class NavigationCacheFlushingListener implements EventListener {

  private static final Logger LOGGER = LoggerFactory.getLogger(
      NavigationCacheFlushingListener.class);

  @Inject
  @Named(NavigationCache.NAME)
  IDocumentReferenceCache<String> navCache;

  @Inject
  private IWebUtilsService webUtils;

  @Override
  public String getName() {
    return NavigationCache.NAME;
  }

  @Override
  public List<Event> getEvents() {
    return Arrays.<Event>asList(new NavigationCreatedEvent(), new NavigationUpdatedEvent(),
        new NavigationDeletedEvent());
  }

  @Override
  public void onEvent(Event event, Object source, Object data) {
    LOGGER.debug("onEvent: event '{}', source '{}', data '{}'", event, source, data);
    if (source instanceof XWikiDocument) {
      navCache.flush(webUtils.getWikiRef((XWikiDocument) source));
    } else {
      LOGGER.error("onEvent: unable to flush cache for source '{}'", source);
    }
  }

}
