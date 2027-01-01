//+------------------------------------------------------------------+
//| Aurum_RSI_Reversal_EA.mq5                                        |
//| RSI oversold/overbought mean-reversion skeleton                  |
//+------------------------------------------------------------------+
#property copyright "Aurum AI"
#property version   "1.00"

input int    InpRSIPeriod = 14;
input double InpOS        = 30;
input double InpOB        = 70;
input double InpLots      = 0.10;
input int    InpSLPoints  = 600;
input int    InpTPPoints  = 900;
input int    InpMagic     = 202703;

int hRsi;

int OnInit()
{
   hRsi = iRSI(_Symbol, PERIOD_CURRENT, InpRSIPeriod, PRICE_CLOSE);
   return hRsi==INVALID_HANDLE ? INIT_FAILED : INIT_SUCCEEDED;
}
void OnDeinit(const int reason){ if(hRsi!=INVALID_HANDLE) IndicatorRelease(hRsi); }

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
   double r[3];
   if(CopyBuffer(hRsi,0,0,3,r)<3) return;
   if(r[2]<InpOS && r[1]>=InpOS) Trade(ORDER_TYPE_BUY);   // exit oversold upward
   if(r[2]>InpOB && r[1]<=InpOB) Trade(ORDER_TYPE_SELL); // exit overbought downward
}
