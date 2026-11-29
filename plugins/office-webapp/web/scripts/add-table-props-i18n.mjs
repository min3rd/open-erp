import fs from 'node:fs';

const dirs = [
  'src/frontend/web/public/i18n',
  'src/frontend/mobile/public/i18n',
  'plugins/office-webapp/web/src/i18n',
];
const en = {
  'office.word.table.splitTable': 'Split Table',
  'office.word.table.props.width': 'Width',
  'office.word.table.props.widthAuto': 'Auto',
  'office.word.table.props.widthPx': 'Custom (px)',
  'office.word.table.props.widthValue': 'Width',
  'office.word.table.props.alignment': 'Table alignment',
  'office.word.table.props.margins': 'Cell margins',
  'office.word.table.props.marginTop': 'Top',
  'office.word.table.props.marginBottom': 'Bottom',
  'office.word.table.props.marginLeft': 'Left',
  'office.word.table.props.marginRight': 'Right',
  'office.word.table.props.borders': 'Borders',
  'office.word.table.props.bordersAll': 'All',
  'office.word.table.props.bordersOutside': 'Outside',
  'office.word.table.props.bordersNone': 'None',
  'office.word.table.props.borderStyle': 'Border line',
  'office.word.table.props.borderWidth': 'Thickness (px)',
  'office.word.table.props.borderColor': 'Colour',
  'office.word.table.props.allowBreak': 'Allow row to break across pages',
  'office.word.table.props.apply': 'Apply',
  'office.word.table.props.hint': 'Changes apply to the selected table.',
};
const vi = {
  'office.word.table.splitTable': 'Tách bảng',
  'office.word.table.props.width': 'Chiều rộng',
  'office.word.table.props.widthAuto': 'Tự động',
  'office.word.table.props.widthPx': 'Tùy chỉnh (px)',
  'office.word.table.props.widthValue': 'Chiều rộng',
  'office.word.table.props.alignment': 'Căn bảng',
  'office.word.table.props.margins': 'Khoảng cách ô',
  'office.word.table.props.marginTop': 'Trên',
  'office.word.table.props.marginBottom': 'Dưới',
  'office.word.table.props.marginLeft': 'Trái',
  'office.word.table.props.marginRight': 'Phải',
  'office.word.table.props.borders': 'Đường viền',
  'office.word.table.props.bordersAll': 'Tất cả',
  'office.word.table.props.bordersOutside': 'Bên ngoài',
  'office.word.table.props.bordersNone': 'Không',
  'office.word.table.props.borderStyle': 'Kiểu viền',
  'office.word.table.props.borderWidth': 'Độ dày (px)',
  'office.word.table.props.borderColor': 'Màu',
  'office.word.table.props.allowBreak': 'Cho phép hàng ngắt qua trang',
  'office.word.table.props.apply': 'Áp dụng',
  'office.word.table.props.hint': 'Thay đổi áp dụng cho bảng đang chọn.',
};

for (const dir of dirs) {
  if (!fs.existsSync(dir)) continue;
  for (const file of fs.readdirSync(dir).filter((name) => name.endsWith('.json'))) {
    const path = `${dir}/${file}`;
    const dictionary = JSON.parse(fs.readFileSync(path, 'utf8'));
    const locale = file.replace(/\.json$/, '');
    const values = locale === 'vi' ? vi : en;
    for (const [key, value] of Object.entries(values)) {
      if (!dictionary[key]) dictionary[key] = value;
    }
    fs.writeFileSync(path, JSON.stringify(dictionary, null, 2) + '\n');
    console.log('updated', path);
  }
}
