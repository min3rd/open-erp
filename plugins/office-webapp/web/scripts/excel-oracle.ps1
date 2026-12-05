param(
  [string]$InputPath = "plugins/office-webapp/web/.tmp/formulas.json",
  [string]$OutputPath = "plugins/office-webapp/web/.tmp/excel-results.json"
)
$ErrorActionPreference = "Stop"
$formulas = Get-Content -LiteralPath $InputPath -Raw -Encoding UTF8 | ConvertFrom-Json
$excel = $null
$book = $null
try {
  $excel = New-Object -ComObject Excel.Application
  $excel.Visible = $false
  $excel.DisplayAlerts = 0
  $book = $excel.Workbooks.Add()
  $sheet = $book.Worksheets.Item(1)
  $sheet.Range("D1").Value2 = 11
  $sheet.Range("H1").Value2 = 10; $sheet.Range("H2").Value2 = 20; $sheet.Range("H3").Value2 = 30; $sheet.Range("H4").Value2 = 40
  $sheet.Range("I1").Value2 = "Việt Nam"; $sheet.Range("I2").Value2 = "Lào"; $sheet.Range("I3").Value2 = "Việt Nam"; $sheet.Range("I4").Value2 = "Campuchia"
  $sheet.Range("J1").Value2 = 2; $sheet.Range("J2").Value2 = 5; $sheet.Range("J3").Value2 = 8; $sheet.Range("J4").Value2 = 9
  $sheet.Range("K1").Value2 = -100; $sheet.Range("K2").Value2 = 30; $sheet.Range("K3").Value2 = 40; $sheet.Range("K4").Value2 = 50
  $sheet.Range("L1").Value2 = "Amount"; $sheet.Range("M1").Value2 = "Country"; $sheet.Range("N1").Value2 = "Qty"
  $sheet.Range("L2").Value2 = 10; $sheet.Range("M2").Value2 = "Việt Nam"; $sheet.Range("N2").Value2 = 2
  $sheet.Range("L3").Value2 = 20; $sheet.Range("M3").Value2 = "Lào"; $sheet.Range("N3").Value2 = 5
  $sheet.Range("L4").Value2 = 30; $sheet.Range("M4").Value2 = "Việt Nam"; $sheet.Range("N4").Value2 = 8
  $sheet.Range("P1").Value2 = "Country"; $sheet.Range("P2").Value2 = "Việt Nam"
  $sheet.Range("P4").Value2 = "Country"; $sheet.Range("P5").Value2 = "Lào"
  $sheet.Range("T1").Value2 = 0.1; $sheet.Range("T2").Value2 = 0.2; $sheet.Range("T3").Value2 = 0.3; $sheet.Range("T4").Value2 = 0.4
  $sheet.Range("U1").Value2 = 1; $sheet.Range("U2").Value2 = 2; $sheet.Range("U3").Value2 = 3; $sheet.Range("U4").Value2 = 4
  $sheet.Range("Q1").Value2 = 1; $sheet.Range("Q2").Value2 = 2; $sheet.Range("Q3").Value2 = 2; $sheet.Range("Q4").Value2 = 3
  $sheet.Range("R1").Value2 = 46023; $sheet.Range("R2").Value2 = 46113; $sheet.Range("R3").Value2 = 46203; $sheet.Range("R4").Value2 = 46295
  $sheet.Range("S1").Value2 = 0.1; $sheet.Range("S2").Value2 = 0.2
  $results = New-Object System.Collections.Generic.List[object]
  for ($i = 0; $i -lt $formulas.Count; $i++) {
    $cell = $sheet.Cells.Item($i + 1, 1)
    $formula = [string]$formulas[$i]
    try {
      $cell.Formula = $formula
      $value = $cell.Value2
      $text = $cell.Text
      $results.Add([pscustomobject]@{
        formula = $formula
        valueType = if ($null -eq $value) { "null" } else { $value.GetType().Name }
        value = $value
        text = $text
      })
    } catch {
      $results.Add([pscustomobject]@{
        formula = $formula
        valueType = "exception"
        value = $null
        text = $_.Exception.Message
      })
    }
  }
  $results | ConvertTo-Json -Depth 5 | Set-Content -LiteralPath $OutputPath -Encoding UTF8
  Write-Output ("ORACLE_OK " + $results.Count)
} finally {
  if ($book) { $book.Close($false) }
  if ($excel) { $excel.Quit() }
}
