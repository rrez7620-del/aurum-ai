//+------------------------------------------------------------------+
//| Aurum_Trend_Pullback_EA.mq5                                      |
//| Buy pullback to EMA in uptrend / sell in downtrend               |
//+------------------------------------------------------------------+
#property copyright "Aurum AI"
#property version   "1.00"

input int    InpEMAPeriod = 21;
input double InpLots      = 0.10;
input int    InpSLPoints  = 500;
input int    InpTPPoints  = 1000;
input int    InpMagic     = 202705;

int hEma;

int OnInit()
{
   hEma = iMA(_Symbol, PERIOD_CURRENT, InpEMAPeriod, 0, MODE_EMA, PRICE_CLOSE);
   return hEma==INVALID_HANDLE ? INIT_FAILED : INIT_SUCCEEDED;
}
void OnDeinit(const int reason){ if(hEma!=INVALID_HANDLE) IndicatorRelease(hEma); }

bool HasPos()
{
   for(int i=PositionsTotal()-1;i>=0;i--)
   {
      if(PositionGetTicket(i)==0) continue;
      if(PositionGetInteger(POSITION_MAGIC)==InpMagic && PositionGetString(POSITION_SYMBOL)==_Symbol)
         return true;
   }
   return false;
}

void Trade(ENUM_ORDER_TYPE type)
{
   if(HasPos()) return;
   MqlTradeRequest req; MqlTradeResult res; ZeroMemory(req); ZeroMemory(res);
   double point=SymbolInfoDouble(_Symbol,SYMBOL_POINT);
   double price=(type==ORDER_TYPE_BUY)?SymbolInfoDouble(_Symbol,SYMBOL_ASK):SymbolInfoDouble(_Symbol,SYMBOL_BID);
   req.action=TRADE_ACTION_DEAL; req.symbol=_Symbol; req.volume=InpLots; req.type=type;
   req.price=price; req.deviation=30; req.magic=InpMagic; req.type_filling=ORDER_FILLING_IOC;
   if(type==ORDER_TYPE_BUY){ req.sl=price-InpSLPoints*point; req.tp=price+InpTPPoints*point; }
   else { req.sl=price+InpSLPoints*point; req.tp=price-InpTPPoints*point; }
   OrderSend(req,res);
}

void OnTick()
{
   double e[5];
   MqlRates rates[];
   if(CopyBuffer(hEma,0,0,5,e)<5) return;
   if(CopyRates(_Symbol, PERIOD_CURRENT,0,5,rates)<5) return;
   ArraySetAsSeries(rates,true);
   // uptrend: EMA rising, price pulled back to EMA and bullish close
   bool uptrend = e[1] > e[3];
   bool downtrend = e[1] < e[3];
   if(uptrend && rates[1].low <= e[1] && rates[1].close > e[1] && rates[1].close > rates[1].open)
      Trade(ORDER_TYPE_BUY);
   if(downtrend && rates[1].high >= e[1] && rates[1].close < e[1] && rates[1].close < rates[1].open)
      Trade(ORDER_TYPE_SELL);
}
