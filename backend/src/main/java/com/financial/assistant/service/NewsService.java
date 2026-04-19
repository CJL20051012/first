package com.financial.assistant.service;

import com.financial.assistant.dto.FinancialNewsView;
import com.financial.assistant.dto.PageResult;
import java.time.LocalDateTime;

public interface NewsService {

  PageResult<FinancialNewsView> getFinancialNews(String keyword, int page, int size);

  int syncFinancialNews();

  int purgeExpiredNews(LocalDateTime expireBefore);
}
