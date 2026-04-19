package com.financial.assistant.service;

import com.financial.assistant.dto.MarketIndexView;
import com.financial.assistant.dto.SectorHotView;
import java.util.List;

public interface MarketService {

  List<MarketIndexView> getMarketIndices();

  int syncMarketIndices();

  List<SectorHotView> getHotSectors(String date, Integer limit);

  int syncHotSectors();
}
