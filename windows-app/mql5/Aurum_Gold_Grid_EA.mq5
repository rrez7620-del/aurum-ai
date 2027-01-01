//+------------------------------------------------------------------+
//| Aurum_Gold_Grid_EA.mq5                                           |
//| EDUCATIONAL grid / averaging skeleton similar to viral demos     |
//| HIGH RISK — can wipe a real account. Demo / Tester only.         |
//| Pattern observed: same-side stacked BUYs, increasing volume.     |
//+------------------------------------------------------------------+
#property copyright "Aurum AI — educational"
#property version   "1.10"
#property description "Grid+averaging on XAUUSD. Not financial advice. Demo only."

input string InpSymbolHint   = "XAUUSD or XAUUSDm"; // broker gold symbol
input double InpBaseLot      = 0.10;   // first layer lot
input double InpLotMult      = 1.5;    // lot multiplier each new layer (viral clips often ~1.5–3)
input int    InpMaxLayers    = 6;      // hard cap on open positions
input int    InpGridPoints   = 300;    // distance between layers (points). Gold often 10pt=0.1 USD
input double InpTakeProfitUSD  = 50.0;   // close ALL when total floating profit reaches this USD
input double InpMaxFloatLossUSD= 500.0;  // emergency close if floating loss worse than this
input double InpMaxMarginPct = 80.0;   // stop opening if margin level below this %
input int    InpMagic        = 202799;
input int    InpSlippage     = 50;
input bool   InpBuyOnly      = true;   // video style: mostly one direction
input bool   InpAllowSell    = false;  // set true for optional sell grid

datetime g_lastBar = 0;

bool IsOur(ulong ticket)
{
   if(!PositionSelectByTicket(ticket)) return false;
   return PositionGetInteger(POSITION_MAGIC)==InpMagic &&
          PositionGetString(POSITION_SYMBOL)==_Symbol;
}

int CountOur()
{
   int n=0;
   for(int i=PositionsTotal()-1;i>=0;i--)
   {
      ulong t=PositionGetTicket(i);
      if(t && IsOur(t)) n++;
   }
   return n;
}

double TotalProfitOur()
{
   double s=0;
   for(int i=PositionsTotal()-1;i>=0;i--)
   {
      ulong t=PositionGetTicket(i);
      if(t && IsOur(t)) s+=PositionGetDouble(POSITION_PROFIT)+PositionGetDouble(POSITION_SWAP);
   }
   return s;
}

double LastOpenPrice(ENUM_POSITION_TYPE type, bool &found)
{
   found=false;
   double price=0;
   datetime newest=0;
   for(int i=PositionsTotal()-1;i>=0;i--)
   {
      ulong t=PositionGetTicket(i);
      if(!t || !IsOur(t)) continue;
      if((ENUM_POSITION_TYPE)PositionGetInteger(POSITION_TYPE)!=type) continue;
      datetime tm=(datetime)PositionGetInteger(POSITION_TIME);
      if(tm>=newest)
      {
         newest=tm;
         price=PositionGetDouble(POSITION_PRICE_OPEN);
         found=true;
      }
   }
   return price;
}

double NextLot(int layers)
{
   double lot = InpBaseLot * MathPow(InpLotMult, layers);
   double step = SymbolInfoDouble(_Symbol, SYMBOL_VOLUME_STEP);
   double minv = SymbolInfoDouble(_Symbol, SYMBOL_VOLUME_MIN);
   double maxv = SymbolInfoDouble(_Symbol, SYMBOL_VOLUME_MAX);
   if(step<=0) step=0.01;
   lot = MathFloor(lot/step)*step;
   if(lot<minv) lot=minv;
   if(lot>maxv) lot=maxv;
   return lot;
}

bool MarginOk()
{
   double ml = AccountInfoDouble(ACCOUNT_MARGIN_LEVEL);
   // when no positions margin level can be 0
   if(CountOur()==0) return true;
   if(ml>0 && ml < InpMaxMarginPct) return false;
   return true;
}

void CloseAllOurs()
{
   for(int i=PositionsTotal()-1;i>=0;i--)
   {
      ulong t=PositionGetTicket(i);
      if(!t || !IsOur(t)) continue;
      MqlTradeRequest req; MqlTradeResult res; ZeroMemory(req); ZeroMemory(res);
      req.action = TRADE_ACTION_DEAL;
      req.position = t;
      req.symbol = _Symbol;
      req.volume = PositionGetDouble(POSITION_VOLUME);
      req.deviation = InpSlippage;
      req.magic = InpMagic;
      req.type_filling = ORDER_FILLING_IOC;
      if((ENUM_POSITION_TYPE)PositionGetInteger(POSITION_TYPE)==POSITION_TYPE_BUY)
      {
         req.type = ORDER_TYPE_SELL;
         req.price = SymbolInfoDouble(_Symbol, SYMBOL_BID);
      }
      else
      {
         req.type = ORDER_TYPE_BUY;
         req.price = SymbolInfoDouble(_Symbol, SYMBOL_ASK);
      }
      if(!OrderSend(req, res))
         Print("Close failed ticket=", t, " err=", GetLastError());
   }
}

bool OpenPos(ENUM_ORDER_TYPE type, double lot)
{
   if(!MarginOk()) return false;
   MqlTradeRequest req; MqlTradeResult res; ZeroMemory(req); ZeroMemory(res);
   req.action = TRADE_ACTION_DEAL;
   req.symbol = _Symbol;
   req.volume = lot;
   req.type = type;
   req.price = (type==ORDER_TYPE_BUY)? SymbolInfoDouble(_Symbol,SYMBOL_ASK): SymbolInfoDouble(_Symbol,SYMBOL_BID);
   req.deviation = InpSlippage;
   req.magic = InpMagic;
   req.type_filling = ORDER_FILLING_IOC;
   // no SL/TP per ticket — basket managed by equity targets (like many viral grids)
   if(!OrderSend(req, res))
   {
      Print("Open failed type=", type, " lot=", lot, " err=", GetLastError());
      return false;
   }
   return true;
}

void ManageBasket()
{
   double fp = TotalProfitOur();
   if(fp >= InpTakeProfitUSD) { CloseAllOurs(); return; }
   if(fp <= -MathAbs(InpMaxFloatLossUSD)) { CloseAllOurs(); return; }
}

void TryAddLayer()
{
   int layers = CountOur();
   if(layers >= InpMaxLayers) return;
   if(!MarginOk()) return;

   double point = SymbolInfoDouble(_Symbol, SYMBOL_POINT);
   if(point<=0) point = 0.01;
   double dist = InpGridPoints * point;

   if(InpBuyOnly || true)
   {
      bool found=false;
      double last = LastOpenPrice(POSITION_TYPE_BUY, found);
      double ask = SymbolInfoDouble(_Symbol, SYMBOL_ASK);
      if(!found)
      {
         OpenPos(ORDER_TYPE_BUY, NextLot(0));
         return;
      }
      // add buy when price drops by grid distance from last buy
      if(ask <= last - dist)
         OpenPos(ORDER_TYPE_BUY, NextLot(layers));
   }

   if(InpAllowSell)
   {
      bool found=false;
      double last = LastOpenPrice(POSITION_TYPE_SELL, found);
      double bid = SymbolInfoDouble(_Symbol, SYMBOL_BID);
      int sells=0;
      for(int i=PositionsTotal()-1;i>=0;i--)
      {
         ulong t=PositionGetTicket(i);
         if(t && IsOur(t) && (ENUM_POSITION_TYPE)PositionGetInteger(POSITION_TYPE)==POSITION_TYPE_SELL) sells++;
      }
      if(!found)
      {
         // optional: don't auto-open sell at start unless you want hedge
      }
      else if(bid >= last + dist && sells < InpMaxLayers)
         OpenPos(ORDER_TYPE_SELL, NextLot(sells));
   }
}

void OnTick()
{
   // work primarily on new bar to avoid spam; still manage basket every tick
   ManageBasket();
   datetime t = iTime(_Symbol, PERIOD_CURRENT, 0);
   if(t == g_lastBar) return;
   g_lastBar = t;
   TryAddLayer();
}

void OnInit()
{
   Print("Aurum Gold Grid EA loaded. DEMO ONLY. Symbol=", _Symbol,
         " BaseLot=", InpBaseLot, " Mult=", InpLotMult, " MaxLayers=", InpMaxLayers);
}
