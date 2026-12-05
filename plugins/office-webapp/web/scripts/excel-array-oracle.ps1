param(
  [string]$InputPath = "plugins/office-webapp/web/scripts/excel-array-formulas.json",
  [string]$OutputPath = "plugins/office-webapp/web/.tmp/excel-array-results.json"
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
  $results = New-Object System.Collections.Generic.List[object]
  foreach ($formula in $formulas) {
    try {
      $sheet.Range("A1:J10").ClearContents() | Out-Null
      $sheet.Range("A1").Formula2 = [string]$formula
      Start-Sleep -Milliseconds 120
      $values = $sheet.Range("A1:J10").Value2
      $texts = $sheet.Range("A1:J10").Text
      $rows = New-Object System.Collections.Generic.List[object]
      for ($r = 1; $r -le 10; $r++) {
        $row = New-Object System.Collections.Generic.List[object]
        for ($c = 1; $c -le 10; $c++) {
          $value = $values[$r, $c]
          $text = [string]$texts[$r, $c]
          if ($value -is [int] -and $value -lt 0) {
            $errorMap = @{ -2146826281 = '#DIV/0!'; -2146826246 = '#N/A'; -2146826259 = '#NAME?'; -2146826288 = '#NULL!'; -2146826252 = '#NUM!'; -2146826265 = '#REF!'; -2146826273 = '#VALUE!' }
            $row.Add($(if ($errorMap.ContainsKey([int]$value)) { $errorMap[[int]$value] } else { $text }))
          }
          elseif ($null -eq $value) { if ($text -ne '') { $row.Add($text) } else { $row.Add($null) } }
          else { $row.Add($value) }
        }
        $rows.Add($row)
      }
      $results.Add([pscustomobject]@{ formula = [string]$formula; rows = $rows })
    } catch {
      $results.Add([pscustomobject]@{ formula = [string]$formula; rows = $null; error = $_.Exception.Message })
    }
  }
  $results | ConvertTo-Json -Depth 6 | Set-Content -LiteralPath $OutputPath -Encoding UTF8
  Write-Output ("ARRAY_ORACLE_OK " + $results.Count)
} finally {
  if ($book) { $book.Close($false) }
  if ($excel) { $excel.Quit() }
}
