//+------------------------------------------------------------------+
//| Aurum_SP2L_EA.mq5                                                |
//| SP2L-style Expert Advisor skeleton for MetaTrader 5              |
//| Generated for Aurum AI Windows companion                         |
//| Test in Strategy Tester on XAUUSD (or your gold symbol)          |
//+------------------------------------------------------------------+
#property copyright "Aurum AI"
#property version   "1.00"
#property strict

input double InpLots          = 0.10;
input double InpSpikeMult     = 1.5;   // Spike body vs neighbors
input double InpMinBodyRatio  = 0.65;  // Body / range
input int    InpSlippage      = 30;
input int    InpMagic         = 202701;
input bool   InpOnlyOneTrade  = true;

int g_ticket = -1;

double Body(const MqlRates &r){ return MathAbs(r.close - r.open); }
double RangeR(const MqlRates &r){ return MathMax(r.high - r.low, _Point); }
bool   Bull(const MqlRates &r){ return r.close >= r.open; }

bool IsSpikeBull(const MqlRates &base, const MqlRates &spike, const MqlRates &conf)
{
   if(!Bull(base) || !Bull(spike)) return false;
   if(Body(spike)/RangeR(spike) < InpMinBodyRatio) return false;
   if(Body(spike) < InpSpikeMult * Body(base)) return false;
   if(Body(spike) < InpSpikeMult * 0.85 * Body(conf)) return false;
   if(conf.low <= base.high) return false; // need P-Gap
   return true;
}

bool IsSpikeBear(const MqlRates &base, const MqlRates &spike, const MqlRates &conf)
{
   if(Bull(base) || Bull(spike)) return false;
   if(Body(spike)/RangeR(spike) < InpMinBodyRatio) return false;
   if(Body(spike) < InpSpikeMult * Body(base)) return false;
   if(Body(spike) < InpSpikeMult * 0.85 * Body(conf)) return false;
   if(conf.high >= base.low) return false;
   return true;
}

bool HasOpenPosition()
{
   for(int i=PositionsTotal()-1; i>=0; --i)
   {
      ulong ticket = PositionGetTicket(i);
      if(ticket==0) continue;
      if(PositionGetInteger(POSITION_MAGIC)==InpMagic &&
         PositionGetString(POSITION_SYMBOL)==_Symbol)
         return true;
   }
   return false;
}

void OpenBuy(double sl, double tp)
{
   MqlTradeRequest req; MqlTradeResult res;
   ZeroMemory(req); ZeroMemory(res);
   req.action = TRADE_ACTION_DEAL;
   req.symbol = _Symbol;
   req.volume = InpLots;
   req.type = ORDER_TYPE_BUY;
   req.price = SymbolInfoDouble(_Symbol, SYMBOL_ASK);
   req.sl = sl; req.tp = tp;
   req.deviation = InpSlippage;
   req.magic = InpMagic;
   req.type_filling = ORDER_FILLING_IOC;
   OrderSend(req, res);
}

void OpenSell(double sl, double tp)
{
   MqlTradeRequest req; MqlTradeResult res;
   ZeroMemory(req); ZeroMemory(res);
   req.action = TRADE_ACTION_DEAL;
   req.symbol = _Symbol;
   req.volume = InpLots;
   req.type = ORDER_TYPE_SELL;
   req.price = SymbolInfoDouble(_Symbol, SYMBOL_BID);
   req.sl = sl; req.tp = tp;
   req.deviation = InpSlippage;
   req.magic = InpMagic;
   req.type_filling = ORDER_FILLING_IOC;
   OrderSend(req, res);
}

void OnTick()
{
   if(InpOnlyOneTrade && HasOpenPosition()) return;

   MqlRates rates[];
   int copied = CopyRates(_Symbol, PERIOD_CURRENT, 0, 20, rates);
   if(copied < 8) return;
   ArraySetAsSeries(rates, true);
   // rates[0]=current forming, rates[1]=last closed ...
   // Use closed bars 2,3,4 as conf,spike,base for stability
   MqlRates conf = rates[2];
   MqlRates spike = rates[3];
   MqlRates base = rates[4];

   if(IsSpikeBull(base, spike, conf))
   {
      // Wait simple pullback: current closed bar lower low
      if(rates[1].low < rates[2].low)
      {
         double entry = rates[2].low;
         double sl = base.low;
         double risk = entry - sl;
         if(risk > 0)
         {
            double tp = entry + risk; // 1R
            OpenBuy(sl, tp);
         }
      }
   }
   else if(IsSpikeBear(base, spike, conf))
   {
      if(rates[1].high > rates[2].high)
      {
         double entry = rates[2].high;
         double sl = base.high;
         double risk = sl - entry;
         if(risk > 0)
         {
            double tp = entry - risk;
            OpenSell(sl, tp);
         }
      }
   }
}
//+------------------------------------------------------------------+
