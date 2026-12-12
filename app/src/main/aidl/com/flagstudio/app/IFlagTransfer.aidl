package com.flagstudio.app;
interface IFlagTransfer {
 String stage(String json) = 0;
 String clear() = 1;
 void destroy() = 16777114;
}
