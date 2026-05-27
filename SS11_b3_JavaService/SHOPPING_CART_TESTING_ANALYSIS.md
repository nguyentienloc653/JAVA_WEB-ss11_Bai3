# Phan 1 - Phan tich logic ShoppingCartService

## Kich ban phuc tap

Nguoi dung A them san pham X vao gio hang voi so luong 5 khi ton kho hien tai cua X la 10. Gio hang cua A luc nay hop le vi 5 <= 10. Ngay sau do, nguoi dung B dat hang thanh cong 6 san pham X, lam ton kho thuc te cua X giam tu 10 xuong 4. Sau khi gia san pham X duoc cap nhat tu 100.000 VND len 120.000 VND, nguoi dung A tiep tuc cap nhat so luong san pham X trong gio hang len 7.

Tai thoi diem A cap nhat, ShoppingCartService khong duoc dua vao du lieu cu trong gio hang de quyet dinh. Service phai doc lai Product hien hanh tu ProductRepository, kiem tra ton kho moi nhat la 4, ap dung gia hien hanh la 120.000 VND, va tu choi cap nhat vi so luong yeu cau 7 vuot qua ton kho. Gio hang cu cua A khong nen bi thay doi mot phan, va CartRepository.save() khong nen duoc goi trong truong hop that bai.

## Diem co the gay loi

1. Kiem tra ton kho dua tren du lieu cu trong CartItem: neu CartItem van giu ton kho hoac Product snapshot luc them vao gio, service co the cho phep A cap nhat len 7 du san pham thuc te chi con 4. Loi nay co the dan den oversell.

2. Tinh tong tien bang gia cu: neu gio hang luu gia tai thoi diem them va khong refresh khi add/update, A co the thanh toan theo gia 100.000 VND thay vi gia hien hanh 120.000 VND. Dieu nay lam sai doanh thu va sai gia niem yet.

3. Cong don so luong khong chat che: khi A them tiep san pham da co trong gio, service phai kiem tra tong so luong moi, khong chi kiem tra so luong them vao. Vi du gio co 5, them 3, ton kho 6 thi phai tu choi vi tong la 8.

4. Quantity khong duong: neu service cho phep 0 hoac so am, nguoi dung co the vo tinh xoa item bang update khong ro rang, hoac tao tong tien am.

5. San pham bi xoa khoi catalog: neu productRepository.findById tra ve Optional.empty(), update quantity khong the tinh gia hien hanh va khong nen thanh cong. Rieng thao tac remove nen xu ly mem: neu item van nam trong cart, service co the xoa item stale theo productId ma khong nem loi product not found.

6. Thay doi khong nguyen tu: neu service sua CartItem truoc khi kiem tra du ton kho, gio hang trong bo nho hoac entity dang quan ly co the bi doi quantity du save() khong chay. Test can xac minh khi loi thi quantity cu van giu nguyen va save() khong duoc goi.

## Ngoai le va hanh vi khong mong muon neu thieu test

- IllegalArgumentException khong ro thong diep khi product/cart/item khong ton tai.
- IllegalStateException do thieu ton kho nhung cart van bi save.
- NullPointerException khi repository tra ve null thay vi Optional.
- Gio hang bi tao sai userId khi add vao cart chua ton tai.
- CartItem bi duplicate thay vi cong don so luong san pham da co.
- Tong tien sai vi khong cap nhat gia hien hanh.
- Khong xoa duoc san pham stale da bi xoa khoi he thong, lam nguoi dung bi ket trong gio hang loi.
