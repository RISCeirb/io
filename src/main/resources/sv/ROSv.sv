/*
 * File: ROSv.sv
 * Created Date: 2023-02-25 12:54:02 pm
 * Author: Mathieu Escouteloup
 * -----
 * Last Modified: 2025-03-16 10:13:45 am
 * Modified By: Mathieu Escouteloup
 * -----
 * License: See LICENSE.md
 * Copyright (c) 2025 HerdWare
 * -----
 * Description: 
 * Source: https://github.com/stnolting/neoTRNG 
 */


module ROSv
  #(  parameter NINV = 3)
  (   input logic   clock,
      input logic   reset,

      input logic   i_en,
      output logic  o_en,
      output logic  o_bit);  

  // ******************************
  //           VERILATOR
  // ******************************  
`ifdef verilator
  logic [31:0]      r_random;
  logic [NINV-1:0]  r_en;
  logic [1:0]       r_sync;

  always_ff @(posedge clock) begin
    if (reset) begin
      r_random <= 32'h0;
      r_en <= 'h0;
      r_sync <= 2'h0;
    end
    else begin
      r_random <= $urandom;
      r_en <= {r_en[NINV-2:0], i_en};;
      r_sync <= {r_sync[0], r_random[0]};
    end  
  end

  assign o_en = r_en[NINV - 1];
  assign o_bit = r_sync[1];
  
  // ******************************
  //             OTHERS
  // ****************************** 
`else
  logic [NINV-1:0]  r_en;
  logic [NINV-1:0]  l_bit;
  logic [NINV-1:0]  w_inv;
  logic [1:0]       r_sync;

  always_comb begin
    for (int i = 0; i < NINV; i++) begin
      l_bit[i] = (i_en == 1'b0) ? 1'b0 :
                  (r_en[i] == 1'b0) ? l_bit[i] :
                    w_inv[i];
    end
    
    w_inv[0] = ~l_bit[NINV - 1];
    for (int i = 1; i < NINV; i++) begin
      w_inv[i] = ~l_bit[i - 1];
    end
  end

  always_ff @(posedge clock) begin
    if (reset) begin
      r_en <= 1'h0;
      r_sync <= 2'h0;
    end
    else begin
      r_en <= {r_en[NINV-2:0], i_en};
      r_sync <= {r_sync[0], l_bit[NINV - 1]};
    end  
  end

  assign o_en = r_en[NINV - 1];
  assign o_bit = r_sync[1];
`endif
endmodule
