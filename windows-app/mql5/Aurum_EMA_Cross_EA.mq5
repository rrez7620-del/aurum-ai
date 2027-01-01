//+------------------------------------------------------------------+
//| Aurum_EMA_Cross_EA.mq5                                           |
//| Fast/Slow EMA crossover for gold / forex                         |
//+------------------------------------------------------------------+
#property copyright "Aurum AI"
#property version   "1.00"

input int    InpFastPeriod = 9;
input int    InpSlowPeriod = 21;
input double InpLots       = 0.10;
input int    InpSLPoints   = 500;
input int    InpTPPoints   = 1000;
input int    InpMagic      = 202702;
input int    InpSlippage   = 30;

int hFast, hSlow;

int OnInit()
{
   hFast = iMA(_Symbol, PERIOD_CURRENT, InpFastPeriod, 0, MODE_EMA, PRICE_CLOSE);
   hSlow = iMA(_Symbol, PERIOD_CURRENT, InpSlowPeriod, 0, MODE_EMA, PRICE_CLOSE);
   return (hFast==INVALID_HANDLE || hSlow==INVALID_HANDLE) ? INIT_FAILED : INIT_SUCCEEDED;
}

void OnDeinit(const int reason)
{
   if(hFast!=INVALID_HANDLE) IndicatorRelease(hFast);
   if(hSlow!=INVALID_HANDLE) IndicatorRelease(hSlow);
}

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
   double point = SymbolInfoDouble(_Symbol, SYMBOL_POINT);
   double price = (type==ORDER_TYPE_BUY)? SymbolInfoDouble(_Symbol,SYMBOL_ASK): SymbolInfoDouble(_Symbol,SYMBOL_BID);
   req.action=TRADE_ACTION_DEAL; req.symbol=_Symbol; req.volume=InpLots; req.type=type;
   req.price=price; req.deviation=InpSlippage; req.magic=InpMagic; req.type_filling=ORDER_FILLING_IOC;
   if(type==ORDER_TYPE_BUY){ req.sl=price-InpSLPoints*point; req.tp=price+InpTPPoints*point; }
   else { req.sl=price+InpSLPoints*point; req.tp=price-InpTPPoints*point; }
   OrderSend(req,res);
}

void OnTick()
{
   double f[3], s[3];
   if(CopyBuffer(hFast,0,0,3,f)<3 || CopyBuffer(hSlow,0,0,3,s)<3) return;
   // cross on closed bars: index 1 vs 2
   if(f[2]<=s[2] && f[1]>s[1]) Trade(ORDER_TYPE_BUY);
   if(f[2]>=s[2] && f[1]<s[1]) Trade(ORDER_TYPE_SELL);
}
