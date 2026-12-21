;"Synthetic routine fixture"
<GLOBAL TEST-SCORE 0>
<ROUTINE TEST-UPDATE (DELTA "AUX" TEMP)
    <SET TEMP <+ ,TEST-SCORE .DELTA>>
    <COND (<L? .TEMP 0> <SET TEMP 0>)
          (T <SETG TEST-SCORE .TEMP>)>
    ;<IGNORED ("Nested" (FORMS))>
    <RETURN .TEMP>>
