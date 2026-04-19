package com.financial.assistant.service;

import com.financial.assistant.dto.PageResult;
import com.financial.assistant.dto.SearchViewpointQuery;
import com.financial.assistant.dto.ViewpointView;

public interface SearchService {

  PageResult<ViewpointView> searchViewpoints(SearchViewpointQuery query, Long userId);
}
