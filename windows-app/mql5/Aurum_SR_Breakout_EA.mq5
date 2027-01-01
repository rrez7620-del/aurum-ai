//+------------------------------------------------------------------+
//| Aurum_SR_Breakout_EA.mq5                                         |
//| Break of recent N-bar high/low                                   |
//+------------------------------------------------------------------+
#property copyright "Aurum AI"
#property version   "1.00"

input int    InpLookback  = 20;
input double InpLots      = 0.10;
input int    InpSLPoints  = 700;
input int    InpTPPoints  = 1400;
input int    InpMagic     = 202704;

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
   MqlRates rates[];
   int n = CopyRates(_Symbol, PERIOD_CURRENT, 1, InpLookback+2, rates);
   if(n < InpLookback+1) return;
   ArraySetAsSeries(rates, true);
   double hh = rates[1].high, ll = rates[1].low;
   for(int i=2;i<=InpLookback;i++)
   {
      if(rates[i].high>hh) hh=rates[i].high;
      if(rates[i].low<ll) ll=rates[i].low;
   }
   // breakout of prior lookback using last closed bar
   if(rates[1].close > hh) Trade(ORDER_TYPE_BUY);
   if(rates[1].close < ll) Trade(ORDER_TYPE_SELL);
}
